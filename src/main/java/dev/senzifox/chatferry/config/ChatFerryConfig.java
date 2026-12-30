package dev.senzifox.chatferry.config;

import com.google.gson.annotations.SerializedName;
import dev.senzifox.chatferry.telegram.api.AccountType;

public record ChatFerryConfig(
	@SerializedName("enabled") boolean isEnabled,
	AccountType accountType,
	AccountConfig bot,
	AccountConfig user,
	long chatId,
	long topicId,
	String language,
	long rateLimitPerMinute,
	Events events,
	PlayerHeadsConfig playerHeads
) {
	public static final ChatFerryConfig DEFAULT = new ChatFerryConfig(
		true,
		AccountType.BOT,
		new AccountConfig("https://api.telegram.org", "CHATFERRY_TOKEN"),
		new AccountConfig("", "CHATFERRY_USER_TOKEN"),
		0,
		0,
		"en_us",
		20,
		new Events(true, true, true),
		new PlayerHeadsConfig(false, 0)
	);

	public AccountConfig activeAccount() {
		return switch (accountType) {
			case BOT -> bot;
			case USER -> user;
		};
	}

	public record Events(boolean chat, boolean joinLeave, boolean serverState) {
	}
}
