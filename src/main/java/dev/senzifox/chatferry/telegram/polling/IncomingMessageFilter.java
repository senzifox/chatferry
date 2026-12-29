package dev.senzifox.chatferry.telegram.polling;

import dev.senzifox.chatferry.telegram.api.Message;

public record IncomingMessageFilter(long chatId, long topicId, long notBeforeEpochSecond, long ignoredAuthorId) {
	public boolean accepts(Message message) {
		if (message.chat() == null || message.chat().id() != chatId) {
			return false;
		}
		if (topicId != 0 && (message.messageThreadId() == null || message.messageThreadId() != topicId)) {
			return false;
		}
		if (message.from() != null && message.from().id() == ignoredAuthorId) {
			return false;
		}
		return !message.isFromAnotherBot() && message.date() >= notBeforeEpochSecond;
	}
}
