package dev.senzifox.chatferry.lifecycle;

import dev.senzifox.chatferry.ChatFerry;
import dev.senzifox.chatferry.config.AccountConfig;
import dev.senzifox.chatferry.config.ChatFerryConfig;
import dev.senzifox.chatferry.config.ConfigFile;
import dev.senzifox.chatferry.config.InvalidConfigException;
import dev.senzifox.chatferry.config.TokenEnvironment;
import dev.senzifox.chatferry.head.HeadEmojiStore;
import dev.senzifox.chatferry.telegram.api.TelegramClient;
import dev.senzifox.chatferry.translation.Phrase;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.server.MinecraftServer;

public final class BridgeControl {
	private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(3);

	private final ConfigFile configFile;
	private final TokenEnvironment tokens;
	private final HeadEmojiStore headStore;
	private MinecraftServer server;
	private volatile ChatFerryConfig config;
	private volatile Bridge bridge;
	private Phrase configProblem;
	private Thread handoverThread;
	private boolean isCheckingAccount;
	private boolean isStopping;

	public BridgeControl(ConfigFile configFile, TokenEnvironment tokens, HeadEmojiStore headStore) {
		this.configFile = configFile;
		this.tokens = tokens;
		this.headStore = headStore;
	}

	public void start(MinecraftServer startedServer) {
		server = startedServer;
		try {
			switchTo(configFile.read());
		} catch (InvalidConfigException exception) {
			configProblem = exception.reason();
			ChatFerry.LOGGER.error("Bridge disabled: {}", exception.getMessage());
			return;
		}
		if (bridge == null) {
			ChatFerry.LOGGER.info("Bridge is turned off in the config");
		}
		relay(ChatFerryConfig.Events::serverState, format -> format.html("chatferry.telegram.started"));
	}

	public void announceStopping() {
		isStopping = true;
		if (bridge != null) {
			bridge.stopReceiving();
		}
		relay(ChatFerryConfig.Events::serverState, format -> format.html("chatferry.telegram.stopping"));
	}

	public void close() {
		if (handoverThread != null) {
			try {
				handoverThread.join();
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
		}
		if (bridge != null) {
			bridge.close(CLOSE_TIMEOUT);
		}
	}

	public void relay(Predicate<ChatFerryConfig.Events> isRelayed, Function<LineFormat, String> htmlLine) {
		Bridge currentBridge = bridge;
		if (currentBridge != null && isRelayed.test(config.events())) {
			currentBridge.sendToTelegram(htmlLine.apply(currentBridge.lineFormat()));
		}
	}

	public Optional<ChatFerryConfig> config() {
		return Optional.ofNullable(config);
	}

	public List<Phrase> state() {
		if (config == null) {
			return List.of(new Phrase("chatferry.state.invalid_config"), configProblem);
		}
		if (bridge == null) {
			return List.of(new Phrase("chatferry.state.turned_off"));
		}
		return Stream.of(Optional.of(bridge.connection()), bridge.sendingFailure(), bridge.headsFailure()).flatMap(Optional::stream).toList();
	}

	public void reload(ChangeReply reply) {
		apply(() -> new ConfigChange(configFile.read(), false, new Phrase("chatferry.command.reloaded")), reply);
	}

	public void set(String field, String valueText, ChangeReply reply) {
		apply(() -> new ConfigChange(configFile.readWith(field, valueText), true, new Phrase("chatferry.command.set", field, valueText)), reply);
	}

	private void apply(ConfigChangeSource source, ChangeReply reply) {
		if (isCheckingAccount) {
			reply.refuse(new Phrase("chatferry.command.busy"));
			return;
		}
		try {
			ConfigChange change = source.read();
			if (replacesAccountOfWorkingBridge(change.config())) {
				checkAccount(change, reply);
			} else {
				finish(change, reply);
			}
		} catch (InvalidConfigException exception) {
			refuse(exception.reason(), reply);
		}
	}

	private boolean replacesAccountOfWorkingBridge(ChatFerryConfig candidate) {
		return bridge != null && candidate.isEnabled() && !BridgeSettings.of(candidate).hasSameAccount(bridge.settings());
	}

	private void checkAccount(ConfigChange change, ChangeReply reply) throws InvalidConfigException {
		TelegramClient client = createClient(change.config());
		isCheckingAccount = true;
		reply.inform(new Phrase("chatferry.command.checking_account"));
		Thread.ofVirtual().name("chatferry-account-check").start(() -> {
			Optional<Phrase> problem = findAccountProblem(client);
			server.execute(() -> finishAccountCheck(change, problem, reply));
		});
	}

	private static Optional<Phrase> findAccountProblem(TelegramClient client) {
		try {
			client.getMe();
			return Optional.empty();
		} catch (IOException exception) {
			return Optional.of(new Phrase("chatferry.command.account_unavailable", exception.getMessage()));
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			return Optional.of(new Phrase("chatferry.command.account_unavailable", exception.toString()));
		}
	}

	private void finishAccountCheck(ConfigChange change, Optional<Phrase> problem, ChangeReply reply) {
		isCheckingAccount = false;
		if (isStopping) {
			return;
		}
		if (problem.isPresent()) {
			refuse(problem.get(), reply);
			return;
		}
		try {
			finish(change, reply);
		} catch (InvalidConfigException exception) {
			refuse(exception.reason(), reply);
		}
	}

	private void finish(ConfigChange change, ChangeReply reply) throws InvalidConfigException {
		if (change.needsSaving()) {
			configFile.write(change.config());
		}
		switchTo(change.config());
		reply.inform(change.confirmation());
	}

	private void refuse(Phrase reason, ChangeReply reply) {
		if (config == null) {
			configProblem = reason;
		}
		reply.refuse(reason);
	}

	private void switchTo(ChatFerryConfig nextConfig) throws InvalidConfigException {
		Bridge previousBridge = bridge;
		Bridge nextBridge = selectBridge(nextConfig, previousBridge);
		config = nextConfig;
		bridge = nextBridge;
		if (nextBridge != previousBridge) {
			handOver(previousBridge, nextBridge);
		} else if (nextBridge != null) {
			nextBridge.allowRefusedHeadsAgain();
		}
	}

	private Bridge selectBridge(ChatFerryConfig nextConfig, Bridge previousBridge) throws InvalidConfigException {
		if (!nextConfig.isEnabled()) {
			return null;
		}
		BridgeSettings settings = BridgeSettings.of(nextConfig);
		if (previousBridge != null && previousBridge.settings().equals(settings)) {
			return previousBridge;
		}
		long previousAccountId = previousBridge == null ? 0 : previousBridge.accountId();
		return new Bridge(server, settings, createClient(nextConfig), headStore, previousAccountId);
	}

	private void handOver(Bridge previousBridge, Bridge nextBridge) {
		Thread earlierHandover = handoverThread;
		handoverThread = Thread.ofVirtual().name("chatferry-handover").start(() -> {
			try {
				if (earlierHandover != null) {
					earlierHandover.join();
				}
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
			if (previousBridge != null) {
				previousBridge.close(CLOSE_TIMEOUT);
			}
			if (nextBridge != null) {
				nextBridge.start();
			}
		});
	}

	private TelegramClient createClient(ChatFerryConfig candidate) throws InvalidConfigException {
		AccountConfig account = candidate.activeAccount();
		return new TelegramClient(account.apiUrl(), candidate.accountType(), tokens.readToken(account.tokenEnvironmentVariable()));
	}

	@FunctionalInterface
	private interface ConfigChangeSource {
		ConfigChange read() throws InvalidConfigException;
	}
}
