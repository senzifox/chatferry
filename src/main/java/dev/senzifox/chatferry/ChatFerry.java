package dev.senzifox.chatferry;

import dev.senzifox.chatferry.command.ConfigCommand;
import dev.senzifox.chatferry.config.ConfigFile;
import dev.senzifox.chatferry.config.ConfigValidator;
import dev.senzifox.chatferry.config.TokenEnvironment;
import dev.senzifox.chatferry.event.MinecraftEvents;
import dev.senzifox.chatferry.head.HeadEmojiStore;
import dev.senzifox.chatferry.lifecycle.BridgeControl;
import java.nio.file.Path;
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
		TokenEnvironment tokens = new TokenEnvironment(System::getenv);
		Path configDirectory = FabricLoader.getInstance().getConfigDir();
		ConfigFile configFile = new ConfigFile(configDirectory.resolve(MOD_ID + ".json"), new ConfigValidator(tokens));
		HeadEmojiStore headStore = new HeadEmojiStore(configDirectory.resolve(MOD_ID + "-heads.json"));
		BridgeControl control = new BridgeControl(configFile, tokens, headStore);
		ServerLifecycleEvents.SERVER_STARTED.register(control::start);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> control.announceStopping());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> control.close());
		MinecraftEvents.register(control);
		new ConfigCommand(control, tokens).register();
	}
}
