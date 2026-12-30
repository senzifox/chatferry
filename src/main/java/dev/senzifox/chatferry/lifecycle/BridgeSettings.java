package dev.senzifox.chatferry.lifecycle;

import dev.senzifox.chatferry.config.AccountConfig;
import dev.senzifox.chatferry.config.ChatFerryConfig;
import dev.senzifox.chatferry.config.PlayerHeadsConfig;
import dev.senzifox.chatferry.telegram.api.AccountType;

record BridgeSettings(AccountType accountType, AccountConfig account, long chatId, long topicId, String language, long rateLimitPerMinute, PlayerHeadsConfig playerHeads) {
	static BridgeSettings of(ChatFerryConfig config) {
		return new BridgeSettings(
			config.accountType(),
			config.activeAccount(),
			config.chatId(),
			config.topicId(),
			config.language(),
			config.rateLimitPerMinute(),
			config.playerHeads()
		);
	}

	boolean showsPlayerHeads() {
		return playerHeads.isEnabled() && accountType == AccountType.BOT;
	}

	boolean hasSameAccount(BridgeSettings other) {
		return accountType == other.accountType && account.equals(other.account);
	}
}
