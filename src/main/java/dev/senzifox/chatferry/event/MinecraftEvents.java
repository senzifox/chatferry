package dev.senzifox.chatferry.event;

import dev.senzifox.chatferry.config.ChatFerryConfig.Events;
import dev.senzifox.chatferry.format.TelegramHtml;
import dev.senzifox.chatferry.lifecycle.BridgeControl;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

public final class MinecraftEvents {
	private MinecraftEvents() {
	}

	public static void register(BridgeControl control) {
		ServerMessageEvents.CHAT_MESSAGE.register((message, sender, chatType) -> control.relay(Events::chat, phrasebook ->
			phrasebook.html("chatferry.telegram.chat", boldName(sender), TelegramHtml.escape(message.decoratedContent().getString()))
		));
		ServerPlayConnectionEvents.JOIN.register((listener, packetSender, server) -> control.relay(Events::joinLeave, phrasebook ->
			phrasebook.html("chatferry.telegram.join", boldName(listener.getPlayer()))
		));
		ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> control.relay(Events::joinLeave, phrasebook ->
			phrasebook.html("chatferry.telegram.leave", boldName(listener.getPlayer()))
		));
	}

	private static String boldName(ServerPlayer player) {
		return TelegramHtml.bold(player.getDisplayName().getString());
	}
}
