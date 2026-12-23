package dev.senzifox.chatferry.telegram.outbox;

import java.util.ArrayList;
import java.util.List;

public final class LineBatcher {
	private LineBatcher() {
	}

	public static List<OutgoingMessage> joinIntoMessages(List<String> lines, int maxLength) {
		List<OutgoingMessage> messages = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		int currentLineCount = 0;
		for (String line : lines) {
			String fitted = line.length() > maxLength ? line.substring(0, maxLength - 1) + "…" : line;
			if (!current.isEmpty() && current.length() + 1 + fitted.length() > maxLength) {
				messages.add(new OutgoingMessage(current.toString(), currentLineCount));
				current.setLength(0);
				currentLineCount = 0;
			}
			if (!current.isEmpty()) {
				current.append('\n');
			}
			current.append(fitted);
			currentLineCount++;
		}
		if (!current.isEmpty()) {
			messages.add(new OutgoingMessage(current.toString(), currentLineCount));
		}
		return messages;
	}
}
