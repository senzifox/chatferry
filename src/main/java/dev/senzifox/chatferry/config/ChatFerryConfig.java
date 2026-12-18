package dev.senzifox.chatferry.config;

import dev.senzifox.chatferry.telegram.api.AccountType;

public record ChatFerryConfig(
	String apiUrl,
	AccountType accountType,
	String tokenEnvironmentVariable,
	long chatId,
	long topicId,
	String language,
	int rateLimitPerMinute,
	Events events
) {
	static final String CLOUD_API_URL = "https://api.telegram.org";

	public static final ChatFerryConfig DEFAULT = new ChatFerryConfig(
		CLOUD_API_URL,
		AccountType.BOT,
		"CHATFERRY_TOKEN",
		0,
		0,
		"ru_ru",
		20,
		new Events(true, true, true)
	);

	public boolean hasTopic() {
		return topicId != 0;
	}

	public record Events(boolean chat, boolean joinLeave, boolean serverState) {
	}
}
