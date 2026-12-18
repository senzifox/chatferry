package dev.senzifox.chatferry.telegram.polling;

import dev.senzifox.chatferry.ChatFerry;
import dev.senzifox.chatferry.telegram.Backoff;
import dev.senzifox.chatferry.telegram.api.Message;
import dev.senzifox.chatferry.telegram.api.TelegramApiException;
import dev.senzifox.chatferry.telegram.api.TelegramClient;
import dev.senzifox.chatferry.telegram.api.Update;
import dev.senzifox.chatferry.telegram.api.User;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class UpdatePoller {
	private static final int LONG_POLL_SECONDS = 30;

	private final TelegramClient client;

	public UpdatePoller(TelegramClient client) {
		this.client = client;
	}

	public Optional<User> fetchAccount() throws InterruptedException {
		Backoff backoff = new Backoff();
		while (true) {
			try {
				return Optional.of(client.getMe());
			} catch (TelegramApiException exception) {
				if (exception.isUnauthorized()) {
					ChatFerry.LOGGER.error("Bot API rejected the token, bridge to Telegram stopped");
					return Optional.empty();
				}
				Duration delay = delayAfterFailure(exception, backoff);
				ChatFerry.LOGGER.warn("Cannot reach Bot API ({}), retrying in {} s", exception.getMessage(), delay.toSeconds());
				Thread.sleep(delay);
			} catch (IOException exception) {
				Duration delay = delayAfterFailure(exception, backoff);
				ChatFerry.LOGGER.warn("Cannot reach Bot API ({}), retrying in {} s", exception.getMessage(), delay.toSeconds());
				Thread.sleep(delay);
			}
		}
	}

	public void run(Consumer<Message> messageConsumer) throws InterruptedException {
		Backoff backoff = new Backoff();
		long offset = 0;
		while (!Thread.currentThread().isInterrupted()) {
			List<Update> updates;
			try {
				updates = client.getUpdates(offset, LONG_POLL_SECONDS);
			} catch (TelegramApiException exception) {
				if (exception.isUnauthorized()) {
					ChatFerry.LOGGER.error("Bot API rejected the token, receiving from Telegram stopped");
					return;
				}
				if (exception.isConflict()) {
					ChatFerry.LOGGER.error("Another client is polling updates with this bot token; ChatFerry needs its own bot");
				}
				Duration delay = delayAfterFailure(exception, backoff);
				ChatFerry.LOGGER.warn("Receiving from Telegram failed ({}), retrying in {} s", exception.getMessage(), delay.toSeconds());
				Thread.sleep(delay);
				continue;
			} catch (IOException exception) {
				Duration delay = backoff.next();
				ChatFerry.LOGGER.warn("Receiving from Telegram failed ({}), retrying in {} s", exception.getMessage(), delay.toSeconds());
				Thread.sleep(delay);
				continue;
			}

			backoff.reset();
			for (Update update : updates) {
				offset = update.updateId() + 1;
				if (update.message() != null) {
					messageConsumer.accept(update.message());
				}
			}
		}
	}

	private static Duration delayAfterFailure(IOException exception, Backoff backoff) {
		if (exception instanceof TelegramApiException apiException) {
			return apiException.retryAfter().orElseGet(backoff::next);
		}
		return backoff.next();
	}
}
