package dev.senzifox.chatferry.command;

import java.util.Locale;
import java.util.Optional;

public final class CommandParser {
	private CommandParser() {
	}

	public static boolean isCommand(String text) {
		return text.startsWith("/");
	}

	public static Optional<String> parseName(String text, String botUsername) {
		if (!isCommand(text)) {
			return Optional.empty();
		}
		String command = text.substring(1).split("\\s+", 2)[0];
		int mentionStart = command.indexOf('@');
		if (mentionStart >= 0) {
			if (!command.substring(mentionStart + 1).equalsIgnoreCase(botUsername)) {
				return Optional.empty();
			}
			command = command.substring(0, mentionStart);
		}
		return command.isEmpty() ? Optional.empty() : Optional.of(command.toLowerCase(Locale.ROOT));
	}
}
