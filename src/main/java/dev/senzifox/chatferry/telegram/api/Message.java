package dev.senzifox.chatferry.telegram.api;

public record Message(long messageId, Long messageThreadId, User from, Chat senderChat, Chat chat, long date, String text) {
	public boolean hasText() {
		return text != null && !text.isBlank();
	}

	public boolean isFromAnotherBot() {
		return from != null && from.isBot() && senderChat == null;
	}

	public String authorName() {
		return from == null ? "?" : from.fullName();
	}
}
