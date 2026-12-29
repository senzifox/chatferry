package dev.senzifox.chatferry.config;

import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

public final class TokenEnvironment {
	private static final Pattern URL_SAFE_TOKEN = Pattern.compile("[A-Za-z0-9:._~+=-]+");

	private final UnaryOperator<String> environment;

	public TokenEnvironment(UnaryOperator<String> environment) {
		this.environment = environment;
	}

	public boolean hasToken(String variable) {
		String token = environment.apply(variable);
		return token != null && !token.isBlank();
	}

	public String readToken(String variable) throws InvalidConfigException {
		if (!hasToken(variable)) {
			throw new InvalidConfigException("chatferry.config.token_missing", variable);
		}
		String token = environment.apply(variable).strip();
		if (!URL_SAFE_TOKEN.matcher(token).matches()) {
			throw new InvalidConfigException("chatferry.config.token_malformed", variable);
		}
		return token;
	}
}
