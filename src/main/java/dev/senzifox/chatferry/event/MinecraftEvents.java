package dev.senzifox.chatferry.event;

import dev.senzifox.chatferry.config.ChatFerryConfig;
import dev.senzifox.chatferry.format.TelegramHtml;
import dev.senzifox.chatferry.lifecycle.Bridge;
import dev.senzifox.chatferry.translation.Phrasebook;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

public final class MinecraftEvents {
	private MinecraftEvents() {
	}

	public static void register(Bridge bridge, Phrasebook phrasebook, ChatFerryConfig.Events events) {
		if (events.chat()) {
			ServerMessageEvents.CHAT_MESSAGE.register((message, sender, chatType) -> bridge.sendToTelegram(
				phrasebook.html("chatferry.telegram.chat", boldName(sender), TelegramHtml.escape(message.decoratedContent().getString()))
			));
		}
		if (events.joinLeave()) {
			ServerPlayConnectionEvents.JOIN.register((listener, packetSender, server) -> bridge.sendToTelegram(
				phrasebook.html("chatferry.telegram.join", boldName(listener.getPlayer()))
			));
			ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> bridge.sendToTelegram(
				phrasebook.html("chatferry.telegram.leave", boldName(listener.getPlayer()))
			));
		}
	}

	private static String boldName(ServerPlayer player) {
		return TelegramHtml.bold(player.getDisplayName().getString());
	}
}
