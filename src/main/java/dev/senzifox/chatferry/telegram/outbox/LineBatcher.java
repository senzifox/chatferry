package dev.senzifox.chatferry.telegram.outbox;

import java.util.ArrayList;
import java.util.List;

public final class LineBatcher {
	private LineBatcher() {
	}

	public static List<String> joinIntoMessages(List<String> lines, int maxLength) {
		List<String> messages = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (String line : lines) {
			String fitted = line.length() > maxLength ? line.substring(0, maxLength - 1) + "…" : line;
			if (!current.isEmpty() && current.length() + 1 + fitted.length() > maxLength) {
				messages.add(current.toString());
				current.setLength(0);
			}
			if (!current.isEmpty()) {
				current.append('\n');
			}
			current.append(fitted);
		}
		if (!current.isEmpty()) {
			messages.add(current.toString());
		}
		return messages;
	}
}
