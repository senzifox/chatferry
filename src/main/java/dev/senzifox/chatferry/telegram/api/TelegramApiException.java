package dev.senzifox.chatferry.telegram.api;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;

public final class TelegramApiException extends IOException {
	private static final int BAD_REQUEST = 400;
	private static final int UNAUTHORIZED = 401;
	private static final int CONFLICT = 409;
	private static final int TOO_MANY_REQUESTS = 429;

	private final int errorCode;
	private final String description;
	private final Integer retryAfterSeconds;

	public TelegramApiException(int errorCode, String description, Integer retryAfterSeconds) {
		super("Bot API error " + errorCode + ": " + description);
		this.errorCode = errorCode;
		this.description = description;
		this.retryAfterSeconds = retryAfterSeconds;
	}

	public Optional<Duration> retryAfter() {
		return retryAfterSeconds == null ? Optional.empty() : Optional.of(Duration.ofSeconds(retryAfterSeconds));
	}

	public boolean isUnauthorized() {
		return errorCode == UNAUTHORIZED;
	}

	public boolean isChatNotFound() {
		return errorCode == BAD_REQUEST && description != null && description.contains("chat not found");
	}

	public boolean isStickerSetMissing() {
		return errorCode == BAD_REQUEST && description != null && description.contains("STICKERSET_INVALID");
	}

	public boolean isCustomEmojiMissing() {
		return errorCode == BAD_REQUEST && description != null && description.contains("DOCUMENT_INVALID");
	}

	public boolean isConflict() {
		return errorCode == CONFLICT;
	}

	public boolean isRejectedRequest() {
		return errorCode >= 400 && errorCode < 500 && errorCode != TOO_MANY_REQUESTS && errorCode != CONFLICT;
	}
}
