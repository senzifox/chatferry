package dev.senzifox.chatferry.telegram;

import java.time.Duration;

public final class Backoff {
	private static final Duration INITIAL_DELAY = Duration.ofSeconds(1);
	private static final Duration MAX_DELAY = Duration.ofSeconds(60);

	private Duration nextDelay = INITIAL_DELAY;

	public Duration next() {
		Duration delay = nextDelay;
		Duration doubled = nextDelay.multipliedBy(2);
		nextDelay = doubled.compareTo(MAX_DELAY) > 0 ? MAX_DELAY : doubled;
		return delay;
	}

	public void reset() {
		nextDelay = INITIAL_DELAY;
	}
}
