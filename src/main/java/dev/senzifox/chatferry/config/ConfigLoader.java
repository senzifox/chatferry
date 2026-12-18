package dev.senzifox.chatferry.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.senzifox.chatferry.telegram.api.AccountType;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public final class ConfigLoader {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private ConfigLoader() {
	}

	public static ChatFerryConfig load(Path file) throws InvalidConfigException {
		if (Files.notExists(file)) {
			writeDefault(file);
			throw new InvalidConfigException("created " + file + ", set chatId there and restart the server");
		}

		ChatFerryConfig config;
		try {
			JsonObject merged = GSON.toJsonTree(ChatFerryConfig.DEFAULT).getAsJsonObject();
			mergeInto(merged, JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject());
			config = GSON.fromJson(merged, ChatFerryConfig.class);
		} catch (IOException | JsonParseException | IllegalStateException exception) {
			throw new InvalidConfigException("cannot read " + file + ": " + exception.getMessage(), exception);
		}
		validate(config);
		return config;
	}

	public static String readToken(ChatFerryConfig config) throws InvalidConfigException {
		String token = System.getenv(config.tokenEnvironmentVariable());
		if (token == null || token.isBlank()) {
			throw new InvalidConfigException("environment variable " + config.tokenEnvironmentVariable() + " with the Telegram token is not set");
		}
		return token.strip();
	}

	private static void writeDefault(Path file) throws InvalidConfigException {
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(ChatFerryConfig.DEFAULT) + "\n", StandardCharsets.UTF_8);
		} catch (IOException exception) {
			throw new InvalidConfigException("cannot create " + file + ": " + exception.getMessage(), exception);
		}
	}

	private static void mergeInto(JsonObject target, JsonObject overrides) {
		for (Map.Entry<String, JsonElement> entry : overrides.entrySet()) {
			JsonElement current = target.get(entry.getKey());
			if (current != null && current.isJsonObject() && entry.getValue().isJsonObject()) {
				mergeInto(current.getAsJsonObject(), entry.getValue().getAsJsonObject());
			} else {
				target.add(entry.getKey(), entry.getValue());
			}
		}
	}

	private static void validate(ChatFerryConfig config) throws InvalidConfigException {
		if (config.apiUrl() == null || !(config.apiUrl().startsWith("http://") || config.apiUrl().startsWith("https://"))) {
			throw new InvalidConfigException("apiUrl must start with http:// or https://");
		}
		if (config.accountType() == null) {
			throw new InvalidConfigException("accountType must be bot or user");
		}
		if (config.accountType() == AccountType.USER && config.apiUrl().startsWith(ChatFerryConfig.CLOUD_API_URL)) {
			throw new InvalidConfigException("accountType user needs apiUrl of a TDLight Bot API server, " + ChatFerryConfig.CLOUD_API_URL + " accepts only bots");
		}
		if (config.tokenEnvironmentVariable() == null || config.tokenEnvironmentVariable().isBlank()) {
			throw new InvalidConfigException("tokenEnvironmentVariable is empty");
		}
		if (config.chatId() == 0) {
			throw new InvalidConfigException("chatId is not set");
		}
		if (config.language() == null || config.language().isBlank()) {
			throw new InvalidConfigException("language is empty");
		}
		if (config.rateLimitPerMinute() < 1) {
			throw new InvalidConfigException("rateLimitPerMinute must be at least 1");
		}
		if (config.events() == null) {
			throw new InvalidConfigException("events must be an object");
		}
	}
}
