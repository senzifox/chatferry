package dev.senzifox.chatferry.telegram.polling;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.senzifox.chatferry.telegram.api.Chat;
import dev.senzifox.chatferry.telegram.api.Message;
import dev.senzifox.chatferry.telegram.api.User;
import org.junit.jupiter.api.Test;

class IncomingMessageFilterTest {
	private static final long CHAT_ID = -100123;
	private static final long STARTED_AT = 1_000;

	private static Message message(long chatId, Long threadId, long date) {
		return new Message(1, threadId, null, null, new Chat(chatId), date, "hi");
	}

	private static Message botMessage(Chat senderChat) {
		User bot = new User(2, true, "Bot", null, "OtherBot", null);
		return new Message(1, null, bot, senderChat, new Chat(CHAT_ID), STARTED_AT, "hi");
	}

	@Test
	void acceptsMessageFromConfiguredChat() {
		assertTrue(new IncomingMessageFilter(CHAT_ID, 0, STARTED_AT, 0).accepts(message(CHAT_ID, null, STARTED_AT)));
	}

	@Test
	void rejectsMessageFromOtherChat() {
		assertFalse(new IncomingMessageFilter(CHAT_ID, 0, STARTED_AT, 0).accepts(message(-100999, null, STARTED_AT)));
	}

	@Test
	void rejectsMessageSentBeforeStart() {
		assertFalse(new IncomingMessageFilter(CHAT_ID, 0, STARTED_AT, 0).accepts(message(CHAT_ID, null, STARTED_AT - 1)));
	}

	@Test
	void rejectsOtherBotsButAcceptsAnonymousAdmins() {
		IncomingMessageFilter filter = new IncomingMessageFilter(CHAT_ID, 0, STARTED_AT, 0);
		assertFalse(filter.accepts(botMessage(null)));
		assertTrue(filter.accepts(botMessage(new Chat(CHAT_ID))));
	}

	@Test
	void acceptsOnlyConfiguredTopic() {
		IncomingMessageFilter filter = new IncomingMessageFilter(CHAT_ID, 7, STARTED_AT, 0);
		assertTrue(filter.accepts(message(CHAT_ID, 7L, STARTED_AT)));
		assertFalse(filter.accepts(message(CHAT_ID, 8L, STARTED_AT)));
		assertFalse(filter.accepts(message(CHAT_ID, null, STARTED_AT)));
	}

	@Test
	void ignoresLinesDeliveredByPreviousAccount() {
		User previousAccount = new User(5, false, "Ferry", null, null, null);
		User member = new User(6, false, "Alex", null, null, null);
		IncomingMessageFilter filter = new IncomingMessageFilter(CHAT_ID, 0, STARTED_AT, previousAccount.id());
		assertFalse(filter.accepts(new Message(1, null, previousAccount, null, new Chat(CHAT_ID), STARTED_AT, "Steve: hi")));
		assertTrue(filter.accepts(new Message(2, null, member, null, new Chat(CHAT_ID), STARTED_AT, "hi")));
	}
}
