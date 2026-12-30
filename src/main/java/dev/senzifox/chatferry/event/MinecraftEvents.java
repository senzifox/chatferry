package dev.senzifox.chatferry.event;

import dev.senzifox.chatferry.config.ChatFerryConfig.Events;
import dev.senzifox.chatferry.format.TelegramHtml;
import dev.senzifox.chatferry.lifecycle.BridgeControl;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public final class MinecraftEvents {
	private MinecraftEvents() {
	}

	public static void register(BridgeControl control) {
		ServerMessageEvents.CHAT_MESSAGE.register((message, sender, chatType) -> control.relay(Events::chat, format ->
			format.html("chatferry.telegram.chat", format.playerHtml(sender), TelegramHtml.escape(message.decoratedContent().getString()))
		));
		ServerPlayConnectionEvents.JOIN.register((listener, packetSender, server) -> control.relay(Events::joinLeave, format ->
			format.html("chatferry.telegram.join", format.playerHtml(listener.getPlayer()))
		));
		ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> control.relay(Events::joinLeave, format ->
			format.html("chatferry.telegram.leave", format.playerHtml(listener.getPlayer()))
		));
	}
}
