package dev.senzifox.chatferry.telegram.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class RateLimiterTest {
	@Test
	void allowsBurstThenAsksToWait() {
		AtomicLong clock = new AtomicLong();
		RateLimiter limiter = new RateLimiter(20, 2, clock::get);
		assertEquals(Duration.ZERO, limiter.tryAcquire());
		assertEquals(Duration.ZERO, limiter.tryAcquire());
		assertEquals(Duration.ofSeconds(3), limiter.tryAcquire());
	}

	@Test
	void refillsOverTime() {
		AtomicLong clock = new AtomicLong();
		RateLimiter limiter = new RateLimiter(20, 1, clock::get);
		limiter.tryAcquire();
		clock.addAndGet(Duration.ofSeconds(3).toNanos());
		assertEquals(Duration.ZERO, limiter.tryAcquire());
	}
}
