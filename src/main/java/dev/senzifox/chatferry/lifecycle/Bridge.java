package dev.senzifox.chatferry.lifecycle;

import dev.senzifox.chatferry.ChatFerry;
import dev.senzifox.chatferry.command.CommandParser;
import dev.senzifox.chatferry.command.TelegramCommands;
import dev.senzifox.chatferry.config.ChatFerryConfig;
import dev.senzifox.chatferry.format.MinecraftText;
import dev.senzifox.chatferry.telegram.api.AccountType;
import dev.senzifox.chatferry.telegram.api.Message;
import dev.senzifox.chatferry.telegram.api.TelegramApiException;
import dev.senzifox.chatferry.telegram.api.TelegramClient;
import dev.senzifox.chatferry.telegram.api.User;
import dev.senzifox.chatferry.telegram.outbox.Outbox;
import dev.senzifox.chatferry.telegram.outbox.RateLimiter;
import dev.senzifox.chatferry.telegram.polling.IncomingMessageFilter;
import dev.senzifox.chatferry.telegram.polling.UpdatePoller;
import dev.senzifox.chatferry.translation.Phrasebook;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

public final class Bridge {
	private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(3);
	private static final int RATE_LIMIT_BURST = 3;

	private final ChatFerryConfig config;
	private final TelegramClient client;
	private final Phrasebook phrasebook;
	private final UpdatePoller poller;
	private final Outbox outbox;
	private Thread receiverThread;

	public Bridge(ChatFerryConfig config, TelegramClient client, Phrasebook phrasebook) {
		this.config = config;
		this.client = client;
		this.phrasebook = phrasebook;
		this.poller = new UpdatePoller(client);
		this.outbox = new Outbox(
			this::sendMessage,
			new RateLimiter(config.rateLimitPerMinute(), RATE_LIMIT_BURST, System::nanoTime)
		);
	}

	public void start(MinecraftServer server) {
		outbox.start();
		if (config.events().serverState()) {
			sendToTelegram(phrasebook.html("chatferry.telegram.started"));
		}
		IncomingMessageFilter filter = new IncomingMessageFilter(config.chatId(), config.topicId(), Instant.now().getEpochSecond());
		receiverThread = Thread.ofVirtual().name("chatferry-receiver").start(() -> receive(server, filter));
	}

	public void announceStopping() {
		if (receiverThread != null) {
			receiverThread.interrupt();
		}
		if (config.events().serverState()) {
			sendToTelegram(phrasebook.html("chatferry.telegram.stopping"));
		}
	}

	public void close() {
		outbox.close(SHUTDOWN_TIMEOUT);
	}

	public void sendToTelegram(String htmlLine) {
		outbox.enqueue(htmlLine);
	}

	private void sendMessage(String html) throws IOException, InterruptedException {
		try {
			client.sendMessage(config.chatId(), config.topicId(), html);
		} catch (TelegramApiException exception) {
			if (config.accountType() != AccountType.USER || !exception.isChatNotFound()) {
				throw exception;
			}
			client.loadChats();
			client.sendMessage(config.chatId(), config.topicId(), html);
		}
	}

	private void receive(MinecraftServer server, IncomingMessageFilter filter) {
		try {
			Optional<User> fetchedAccount = poller.fetchAccount();
			if (fetchedAccount.isEmpty()) {
				return;
			}
			User account = fetchedAccount.get();
			ChatFerry.LOGGER.info("Connected to Telegram as {}", account.handle());
			if (!account.canReadGroupChat()) {
				ChatFerry.LOGGER.warn("{} sees only commands in groups: disable privacy mode in BotFather or make the bot an admin", account.handle());
			}
			TelegramCommands commands = new TelegramCommands(server, phrasebook, this::sendToTelegram, account.username());
			poller.run(message -> relayToMinecraft(server, filter, commands, message));
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	private void relayToMinecraft(MinecraftServer server, IncomingMessageFilter filter, TelegramCommands commands, Message message) {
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
