package dev.senzifox.chatferry.config;

import dev.senzifox.chatferry.telegram.api.AccountType;
import dev.senzifox.chatferry.translation.Phrasebook;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Pattern;

public final class ConfigValidator {
	private static final String CLOUD_API_HOST = "api.telegram.org";
	private static final int MAX_PORT = 65535;
	private static final Pattern VARIABLE_NAME = Pattern.compile("[A-Z][A-Z0-9_]*");

	private final TokenEnvironment tokens;

	public ConfigValidator(TokenEnvironment tokens) {
		this.tokens = tokens;
	}

	void validate(ChatFerryConfig config) throws InvalidConfigException {
		if (config.accountType() == null) {
			throw new InvalidConfigException("chatferry.config.unknown_account_type");
		}
		validateAccount("bot", config.bot());
		validateAccount("user", config.user());
		if (isCloudApi(config.user().apiUrl())) {
			throw new InvalidConfigException("chatferry.config.cloud_rejects_users", CLOUD_API_HOST);
		}
		if (!Phrasebook.isAvailable(config.language())) {
			throw new InvalidConfigException("chatferry.config.unknown_language", config.language());
		}
		if (config.rateLimitPerMinute() < 1) {
			throw new InvalidConfigException("chatferry.config.rate_limit_too_low");
		}
		if (config.playerHeads().isEnabled() && config.playerHeads().ownerId() < 1) {
			throw new InvalidConfigException("chatferry.config.heads_owner_missing");
		}
		if (config.isEnabled()) {
			validateReadiness(config);
		}
	}

	private void validateReadiness(ChatFerryConfig config) throws InvalidConfigException {
		if (config.chatId() == 0) {
			throw new InvalidConfigException("chatferry.config.chat_missing");
		}
		if (config.activeAccount().apiUrl().isEmpty()) {
			throw new InvalidConfigException("chatferry.config.api_url_missing", config.accountType() == AccountType.USER ? "user.apiUrl" : "bot.apiUrl");
		}
		tokens.readToken(config.activeAccount().tokenEnvironmentVariable());
	}

	private static void validateAccount(String section, AccountConfig account) throws InvalidConfigException {
		if (!account.apiUrl().isEmpty() && !isHttpAddress(account.apiUrl())) {
			throw new InvalidConfigException("chatferry.config.api_url_malformed", section + ".apiUrl");
		}
		if (!VARIABLE_NAME.matcher(account.tokenEnvironmentVariable()).matches()) {
			throw new InvalidConfigException("chatferry.config.token_variable_malformed", section + ".tokenEnvironmentVariable");
		}
	}

	private static boolean isHttpAddress(String apiUrl) {
		try {
			URI uri = new URI(apiUrl);
			return ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
				&& uri.getHost() != null
				&& uri.getPort() <= MAX_PORT
				&& uri.getRawUserInfo() == null
				&& uri.getRawQuery() == null
				&& uri.getRawFragment() == null;
		} catch (URISyntaxException exception) {
			return false;
		}
	}

	private static boolean isCloudApi(String apiUrl) {
		return !apiUrl.isEmpty() && CLOUD_API_HOST.equalsIgnoreCase(URI.create(apiUrl).getHost());
	}
}
