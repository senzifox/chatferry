package dev.senzifox.chatferry.telegram.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class OutboxTest {
	private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(3);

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
