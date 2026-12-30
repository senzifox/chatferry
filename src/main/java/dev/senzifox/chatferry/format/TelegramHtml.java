package dev.senzifox.chatferry.format;

import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class TelegramHtml {
	private static final Pattern CUSTOM_EMOJI = Pattern.compile("<tg-emoji emoji-id=\"(\\w+)\">[^<]*</tg-emoji> ?");

	private TelegramHtml() {
	}

	public static String escape(String plainText) {
		StringBuilder escaped = new StringBuilder(plainText.length());
		for (int index = 0; index < plainText.length(); index++) {
			char character = plainText.charAt(index);
			switch (character) {
				case '&' -> escaped.append("&amp;");
				case '<' -> escaped.append("&lt;");
				case '>' -> escaped.append("&gt;");
				default -> escaped.append(character);
			}
		}
		return escaped.toString();
	}

	public static String customEmoji(String emojiId) {
		return "<tg-emoji emoji-id=\"" + emojiId + "\">👤</tg-emoji>";
	}

	public static Set<String> findCustomEmojiIds(String html) {
		return CUSTOM_EMOJI.matcher(html).results().map(match -> match.group(1)).collect(Collectors.toSet());
	}

	public static String removeCustomEmoji(String html) {
		return CUSTOM_EMOJI.matcher(html).replaceAll("");
	}

	public static String bold(String plainText) {
		return "<b>" + escape(plainText) + "</b>";
	}
}
