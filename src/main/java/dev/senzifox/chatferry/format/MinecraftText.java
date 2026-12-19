package dev.senzifox.chatferry.format;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class MinecraftText {
	private static final int MAX_TEXT_LENGTH = 1000;

	private MinecraftText() {
	}

	public static Component fromTelegram(String authorName, String text) {
		return Component.literal("[TG] ").withStyle(ChatFormatting.AQUA)
			.append(Component.literal(sanitize(authorName) + ": ").withStyle(ChatFormatting.WHITE))
			.append(Component.literal(sanitize(text)).withStyle(ChatFormatting.WHITE));
	}

	static String sanitize(String text) {
		String singleLine = text.replace('\n', ' ').replace('\r', ' ').replace("§", "");
		return singleLine.length() > MAX_TEXT_LENGTH ? singleLine.substring(0, MAX_TEXT_LENGTH) + "…" : singleLine;
	}
}
