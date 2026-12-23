package dev.senzifox.chatferry.telegram.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class LineBatcherTest {
	@Test
	void joinsLinesThatFit() {
		assertEquals(List.of(new OutgoingMessage("one\ntwo", 2)), LineBatcher.joinIntoMessages(List.of("one", "two"), 10));
	}

	@Test
	void startsNewMessageWhenLimitIsReached() {
		assertEquals(List.of(new OutgoingMessage("one\ntwo", 2), new OutgoingMessage("three", 1)), LineBatcher.joinIntoMessages(List.of("one", "two", "three"), 8));
	}

	@Test
	void truncatesLineLongerThanLimit() {
		assertEquals(List.of(new OutgoingMessage("abcd…", 1)), LineBatcher.joinIntoMessages(List.of("abcdefgh"), 5));
	}
}
