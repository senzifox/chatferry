package dev.senzifox.chatferry.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.senzifox.chatferry.ChatFerry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ConfigFile {
	private final Path path;
	private final ConfigValidator validator;

	public ConfigFile(Path path, ConfigValidator validator) {
		this.path = path;
		this.validator = validator;
	}

	public ChatFerryConfig read() throws InvalidConfigException {
		return toValidConfig(readJson());
	}

	public ChatFerryConfig readWith(String field, String valueText) throws InvalidConfigException {
		JsonObject json = readJson();
		ConfigFields.set(json, field, valueText);
		return toValidConfig(json);
	}

	public void write(ChatFerryConfig config) throws InvalidConfigException {
		Path draft = path.resolveSibling(path.getFileName() + ".tmp");
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(draft, ConfigFields.GSON.toJson(config) + "\n", StandardCharsets.UTF_8);
			Files.move(draft, path, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException exception) {
			throw new InvalidConfigException("chatferry.config.unwritable", path.toString(), exception.toString());
		}
	}

	private JsonObject readJson() throws InvalidConfigException {
		if (Files.notExists(path)) {
			write(ChatFerryConfig.DEFAULT);
			ChatFerry.LOGGER.info("Created {}", path);
		}
		JsonObject json = ConfigFields.toJson(ChatFerryConfig.DEFAULT);
		try {
			ConfigFields.merge(json, JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)));
		} catch (IOException | JsonParseException exception) {
			throw new InvalidConfigException("chatferry.config.unreadable", path.toString(), exception.toString());
		}
		return json;
	}

	private ChatFerryConfig toValidConfig(JsonObject json) throws InvalidConfigException {
		ChatFerryConfig config = ConfigFields.GSON.fromJson(json, ChatFerryConfig.class);
		validator.validate(config);
		return config;
	}
}
