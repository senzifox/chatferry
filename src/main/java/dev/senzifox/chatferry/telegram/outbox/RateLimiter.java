package dev.senzifox.chatferry.telegram.outbox;

import java.time.Duration;
import java.util.function.LongSupplier;

public final class RateLimiter {
	private static final long NANOS_PER_MINUTE = Duration.ofMinutes(1).toNanos();

	private final long nanosPerMessage;
	private final long burstAllowanceNanos;
	private final LongSupplier nanoClock;
	private long nextFreeSlotNanos;

	public RateLimiter(long messagesPerMinute, int burst, LongSupplier nanoClock) {
		this.nanosPerMessage = NANOS_PER_MINUTE / messagesPerMinute;
		this.burstAllowanceNanos = (burst - 1) * nanosPerMessage;
		this.nanoClock = nanoClock;
		this.nextFreeSlotNanos = nanoClock.getAsLong();
	}

	public synchronized Duration tryAcquire() {
		long now = nanoClock.getAsLong();
		long slot = Math.max(nextFreeSlotNanos, now);
		long excess = slot - now - burstAllowanceNanos;
		if (excess > 0) {
			return Duration.ofNanos(excess);
		}
		nextFreeSlotNanos = slot + nanosPerMessage;
		return Duration.ZERO;
	}
}
