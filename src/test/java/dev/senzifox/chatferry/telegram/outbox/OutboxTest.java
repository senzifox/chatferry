package dev.senzifox.chatferry.telegram.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class OutboxTest {
	private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(3);

	@Test
	void sendsRemainingLinesOnCloseWhenRateLimitIsExhausted() {
		List<String> sentMessages = new CopyOnWriteArrayList<>();
		RateLimiter exhaustedLimiter = new RateLimiter(1, 1, () -> 0);
		exhaustedLimiter.tryAcquire();
		Outbox outbox = new Outbox(sentMessages::add, exhaustedLimiter);
		outbox.start();

		outbox.enqueue("stopping");
		outbox.enqueue("player left");
		outbox.close(CLOSE_TIMEOUT);

		assertEquals(List.of("stopping", "player left"), sentMessages.stream().flatMap(String::lines).toList());
		assertEquals(0, outbox.undeliveredLineCount());
	}

	@Test
	void countsLinesTakenFromQueueAsUndelivered() throws InterruptedException {
		CountDownLatch sendingStarted = new CountDownLatch(1);
		Outbox outbox = new Outbox(html -> {
			sendingStarted.countDown();
			Thread.sleep(CLOSE_TIMEOUT);
		}, new RateLimiter(20, 3, System::nanoTime));
		outbox.enqueue("first");
		outbox.enqueue("second");
		outbox.start();
		assertTrue(sendingStarted.await(CLOSE_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));

		outbox.enqueue("third");
		outbox.close(Duration.ofMillis(100));

		assertEquals(3, outbox.undeliveredLineCount());
	}
}
