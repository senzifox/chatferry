package dev.senzifox.chatferry;

import dev.senzifox.chatferry.config.ChatFerryConfig;
import dev.senzifox.chatferry.config.ConfigFile;
import dev.senzifox.chatferry.config.ConfigValidator;
import dev.senzifox.chatferry.config.InvalidConfigException;
import dev.senzifox.chatferry.config.TokenEnvironment;
import dev.senzifox.chatferry.event.MinecraftEvents;
import dev.senzifox.chatferry.lifecycle.Bridge;
import dev.senzifox.chatferry.telegram.api.TelegramClient;
import dev.senzifox.chatferry.translation.Phrasebook;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ChatFerry implements DedicatedServerModInitializer {
	public static final String MOD_ID = "chatferry";
	public static final Logger LOGGER = LoggerFactory.getLogger("ChatFerry");

	@Override
	public void onInitializeServer() {
		ChatFerryConfig config;
		String token;
		try {
			TokenEnvironment tokens = new TokenEnvironment(System::getenv);
			config = new ConfigFile(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json"), new ConfigValidator(tokens)).read();
			if (!config.isEnabled()) {
				LOGGER.info("Bridge is turned off in the config");
				return;
			}
			token = tokens.readToken(config.activeAccount().tokenEnvironmentVariable());
		} catch (InvalidConfigException exception) {
			LOGGER.error("Bridge disabled: {}", exception.getMessage());
			return;
		}

		Phrasebook phrasebook = Phrasebook.load(config.language());
		Bridge bridge = new Bridge(config, new TelegramClient(config.activeAccount().apiUrl(), config.accountType(), token), phrasebook);
		ServerLifecycleEvents.SERVER_STARTED.register(bridge::start);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> bridge.announceStopping());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> bridge.close());
		MinecraftEvents.register(bridge, phrasebook, config.events());
	}
}
