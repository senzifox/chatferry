package dev.senzifox.chatferry.format;

public final class TelegramHtml {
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

	public static String bold(String plainText) {
		return "<b>" + escape(plainText) + "</b>";
	}
}
