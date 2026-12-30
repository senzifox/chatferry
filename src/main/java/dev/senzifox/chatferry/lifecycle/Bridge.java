package dev.senzifox.chatferry.lifecycle;

import dev.senzifox.chatferry.ChatFerry;
import dev.senzifox.chatferry.command.CommandParser;
import dev.senzifox.chatferry.command.TelegramCommands;
import dev.senzifox.chatferry.format.MinecraftText;
import dev.senzifox.chatferry.format.TelegramHtml;
import dev.senzifox.chatferry.head.HeadEmojiStore;
import dev.senzifox.chatferry.head.PlayerHeads;
import dev.senzifox.chatferry.telegram.api.AccountType;
import dev.senzifox.chatferry.telegram.api.Message;
import dev.senzifox.chatferry.telegram.api.TelegramApiException;
import dev.senzifox.chatferry.telegram.api.TelegramClient;
import dev.senzifox.chatferry.telegram.api.User;
import dev.senzifox.chatferry.telegram.outbox.Outbox;
import dev.senzifox.chatferry.telegram.outbox.RateLimiter;
import dev.senzifox.chatferry.telegram.polling.IncomingMessageFilter;
import dev.senzifox.chatferry.telegram.polling.UpdatePoller;
import dev.senzifox.chatferry.translation.Phrase;
import dev.senzifox.chatferry.translation.Phrasebook;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

final class Bridge {
	private static final int RATE_LIMIT_BURST = 3;

	private final MinecraftServer server;
	private final BridgeSettings settings;
	private final TelegramClient client;
	private final Phrasebook phrasebook;
	private final Optional<PlayerHeads> heads;
	private final LineFormat lineFormat;
	private final IncomingMessageFilter filter;
	private final UpdatePoller poller;
	private final Outbox outbox;
	private volatile Phrase connection = new Phrase("chatferry.state.connecting");
	private volatile String sendingFailure;
	private volatile long accountId;
	private volatile Thread receiverThread;
	private volatile Thread headsThread;

	Bridge(MinecraftServer server, BridgeSettings settings, TelegramClient client, HeadEmojiStore headStore, long previousAccountId) {
		this.server = server;
		this.settings = settings;
		this.client = client;
		this.phrasebook = Phrasebook.load(settings.language());
		this.heads = settings.showsPlayerHeads()
			? Optional.of(new PlayerHeads(client, settings.playerHeads().ownerId(), headStore))
			: Optional.empty();
		this.lineFormat = new LineFormat(phrasebook, heads);
		this.filter = new IncomingMessageFilter(settings.chatId(), settings.topicId(), Instant.now().getEpochSecond(), previousAccountId);
		this.poller = new UpdatePoller(client);
		this.outbox = new Outbox(
			this::sendMessage,
			new RateLimiter(settings.rateLimitPerMinute(), RATE_LIMIT_BURST, System::nanoTime)
		);
	}

	BridgeSettings settings() {
		return settings;
	}

	LineFormat lineFormat() {
		return lineFormat;
	}

	long accountId() {
		return accountId;
	}

	Phrase connection() {
		return connection;
	}

	Optional<Phrase> sendingFailure() {
		return Optional.ofNullable(sendingFailure).map(reason -> new Phrase("chatferry.state.sending_failed", reason));
	}

	Optional<Phrase> headsFailure() {
		return heads.flatMap(PlayerHeads::failure).map(reason -> new Phrase("chatferry.state.heads_failed", reason));
	}

	void allowRefusedHeadsAgain() {
		heads.ifPresent(PlayerHeads::allowRefusedAgain);
	}

	void start() {
		outbox.start();
		receiverThread = Thread.ofVirtual().name("chatferry-receiver").start(this::receive);
	}

	void stopReceiving() {
		if (receiverThread != null) {
			receiverThread.interrupt();
		}
		if (headsThread != null) {
			headsThread.interrupt();
		}
	}

	void close(Duration timeout) {
		stopReceiving();
		outbox.close(timeout);
	}

	void sendToTelegram(String htmlLine) {
		outbox.enqueue(htmlLine);
	}

	private void sendMessage(String html) throws IOException, InterruptedException {
		try {
			sendWithHeads(html);
			sendingFailure = null;
		} catch (IOException exception) {
			sendingFailure = exception.getMessage();
			throw exception;
		}
	}

	private void sendWithHeads(String html) throws IOException, InterruptedException {
		try {
			sendOrLoadChats(html);
		} catch (TelegramApiException exception) {
			if (heads.isEmpty() || !exception.isCustomEmojiMissing()) {
				throw exception;
			}
			ChatFerry.LOGGER.warn("Telegram no longer knows some player heads, creating them again");
			heads.get().recreate(TelegramHtml.findCustomEmojiIds(html));
			sendOrLoadChats(TelegramHtml.removeCustomEmoji(html));
		}
	}

	private void sendOrLoadChats(String html) throws IOException, InterruptedException {
		try {
			client.sendMessage(settings.chatId(), settings.topicId(), html);
		} catch (TelegramApiException exception) {
			if (settings.accountType() != AccountType.USER || !exception.isChatNotFound()) {
				throw exception;
			}
			client.loadChats();
			client.sendMessage(settings.chatId(), settings.topicId(), html);
		}
	}

	private void receive() {
		try {
			Optional<User> fetchedAccount = poller.fetchAccount();
			if (fetchedAccount.isEmpty()) {
				connection = new Phrase("chatferry.state.token_rejected");
				return;
			}
			User account = fetchedAccount.get();
			accountId = account.id();
			connection = new Phrase("chatferry.state.connected", account.handle());
			ChatFerry.LOGGER.info("Connected to Telegram as {}", account.handle());
			if (!account.canReadGroupChat()) {
				ChatFerry.LOGGER.warn("{} sees only commands in groups: disable privacy mode in BotFather or make the bot an admin", account.handle());
			}
			heads.ifPresent(playerHeads -> startHeads(playerHeads, account.username()));
			TelegramCommands commands = new TelegramCommands(server, phrasebook, this::sendToTelegram, account.username());
			poller.run(message -> relayToMinecraft(commands, message));
			connection = new Phrase("chatferry.state.token_rejected");
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	private void startHeads(PlayerHeads playerHeads, String botUsername) {
		headsThread = Thread.ofVirtual().name("chatferry-heads").start(() -> {
			try {
				playerHeads.run(botUsername);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
		});
	}

	private void relayToMinecraft(TelegramCommands commands, Message message) {
		if (!filter.accepts(message) || !message.hasText()) {
			return;
		}
		if (CommandParser.isCommand(message.text())) {
			try {
				commands.execute(message.text());
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
			return;
		}
		Component line = MinecraftText.fromTelegram(message.authorName(), message.text());
		server.execute(() -> server.getPlayerList().broadcastSystemMessage(line, false));
	}
}
