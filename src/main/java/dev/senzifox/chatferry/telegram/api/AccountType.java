package dev.senzifox.chatferry.telegram.api;

import com.google.gson.annotations.SerializedName;

public enum AccountType {
	@SerializedName("bot")
	BOT("bot"),
	@SerializedName("user")
	USER("user");

	private final String urlPrefix;

	AccountType(String urlPrefix) {
		this.urlPrefix = urlPrefix;
	}

	String urlPrefix() {
		return urlPrefix;
	}
}
