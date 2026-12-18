package dev.senzifox.chatferry.config;

public final class InvalidConfigException extends Exception {
	public InvalidConfigException(String message) {
		super(message);
	}

	public InvalidConfigException(String message, Throwable cause) {
		super(message, cause);
	}
}
