package dev.senzifox.chatferry.telegram.outbox;

import dev.senzifox.chatferry.ChatFerry;
import dev.senzifox.chatferry.telegram.Backoff;
import dev.senzifox.chatferry.telegram.api.TelegramApiException;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class Outbox {
	private static final int CAPACITY = 500;
	private static final int TELEGRAM_MESSAGE_LIMIT = 4096;
	private static final Duration BATCH_WINDOW = Duration.ofMillis(1500);
	private static final Duration IDLE_POLL = Duration.ofMillis(250);

	private final MessageSender sender;
	private final RateLimiter rateLimiter;
	private final LinkedBlockingDeque<String> lines = new LinkedBlockingDeque<>(CAPACITY);
	private final AtomicInteger undeliveredLineCount = new AtomicInteger();
	private final AtomicLong droppedLineCount = new AtomicLong();
	private final CountDownLatch closeSignal = new CountDownLatch(1);
	private volatile boolean isClosing;
	private Thread senderThread;

	public Outbox(MessageSender sender, RateLimiter rateLimiter) {
		this.sender = sender;
		this.rateLimiter = rateLimiter;
	}

	public void start() {
		senderThread = Thread.ofVirtual().name("chatferry-outbox").start(this::runSendLoop);
	}

	public void enqueue(String htmlLine) {
		undeliveredLineCount.incrementAndGet();
		while (!lines.offerLast(htmlLine)) {
			if (lines.pollFirst() != null) {
				undeliveredLineCount.decrementAndGet();
				droppedLineCount.incrementAndGet();
			}
		}
	}

	public void close(Duration timeout) {
		isClosing = true;
		closeSignal.countDown();
		if (senderThread == null) {
			return;
		}
		try {
			if (!senderThread.join(timeout)) {
				senderThread.interrupt();
				ChatFerry.LOGGER.warn("Last messages were not sent in {} s, {} lines lost", timeout.toSeconds(), undeliveredLineCount());
			}
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	int undeliveredLineCount() {
		return undeliveredLineCount.get();
	}

	private void runSendLoop() {
		try {
			while (!(isClosing && lines.isEmpty())) {
				String first = lines.pollFirst(IDLE_POLL.toMillis(), TimeUnit.MILLISECONDS);
				if (first == null) {
					continue;
				}
				if (!isClosing) {
					sleepUntilClosing(BATCH_WINDOW);
				}
				List<String> batch = new ArrayList<>();
				batch.add(first);
				lines.drainTo(batch);
				for (OutgoingMessage message : LineBatcher.joinIntoMessages(batch, TELEGRAM_MESSAGE_LIMIT)) {
					deliver(message.html());
					undeliveredLineCount.addAndGet(-message.lineCount());
				}
				reportDroppedLines();
			}
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	private void deliver(String message) throws InterruptedException {
		Backoff backoff = new Backoff();
		while (true) {
			waitForRateLimit();
			try {
				sender.send(message);
				return;
			} catch (TelegramApiException exception) {
				if (exception.retryAfter().isPresent()) {
					Thread.sleep(exception.retryAfter().get());
					continue;
				}
				if (exception.isRejectedRequest()) {
					ChatFerry.LOGGER.warn("Telegram rejected a message, skipping it: {}", exception.getMessage());
					return;
				}
				retryLater(exception, backoff);
			} catch (IOException exception) {
				retryLater(exception, backoff);
			}
		}
	}

	private void waitForRateLimit() throws InterruptedException {
		Duration wait;
		while (!isClosing && !(wait = rateLimiter.tryAcquire()).isZero()) {
			sleepUntilClosing(wait);
		}
	}

	private void sleepUntilClosing(Duration duration) throws InterruptedException {
		if (isClosing) {
			Thread.sleep(duration);
		} else {
			closeSignal.await(duration.toNanos(), TimeUnit.NANOSECONDS);
		}
	}

	private void retryLater(IOException exception, Backoff backoff) throws InterruptedException {
		Duration delay = backoff.next();
		ChatFerry.LOGGER.warn("Sending to Telegram failed ({}), retrying in {} s", exception.getMessage(), delay.toSeconds());
		sleepUntilClosing(delay);
	}

	private void reportDroppedLines() {
		long dropped = droppedLineCount.getAndSet(0);
		if (dropped > 0) {
			ChatFerry.LOGGER.warn("Outbox was full, {} oldest lines were dropped", dropped);
		}
	}
}
