package dev.senzifox.chatferry.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.senzifox.chatferry.telegram.api.AccountType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigFileTest {
	private static final String BOT_TOKEN = "1:botSecret";

	@TempDir
	Path directory;

	private final Map<String, String> environment = new HashMap<>(Map.of("CHATFERRY_TOKEN", BOT_TOKEN));
	private Path path;
	private ConfigFile configFile;

	@BeforeEach
	void createConfigFile() {
		path = directory.resolve("chatferry.json");
		configFile = new ConfigFile(path, new ConfigValidator(new TokenEnvironment(environment::get)));
	}

	@Test
	void createsDefaultFileAndAsksForChat() {
		assertRefused("chatferry.config.chat_missing");
		assertTrue(Files.exists(path));
	}

	@Test
	void fillsMissingKeysWithDefaults() throws Exception {
		Files.writeString(path, "{\"chatId\": -100123, \"events\": {\"chat\": false}}");

		ChatFerryConfig config = configFile.read();

		assertEquals(-100123, config.chatId());
		assertEquals(ChatFerryConfig.DEFAULT.bot(), config.bot());
		assertEquals(new ChatFerryConfig.Events(false, true, true), config.events());
	}

	@Test
	void setsEveryFieldAndReadsItBack() throws Exception {
		environment.put("OTHER_BOT", "2:secret");
		Map<String, String> valueTexts = Map.of(
			"enabled", "false",
			"accountType", "user",
			"bot.apiUrl", "http://10.0.0.1:8081",
			"bot.tokenEnvironmentVariable", "OTHER_BOT",
			"user.apiUrl", "http://10.0.0.2:8081/tdlight",
			"user.tokenEnvironmentVariable", "OTHER_USER",
			"chatId", "-100123",
			"topicId", "7",
			"language", "ru_ru",
			"rateLimitPerMinute", "5"
		);
		configFile.write(ChatFerryConfig.DEFAULT);
		configFile.write(configFile.readWith("enabled", "false"));
		for (Map.Entry<String, String> entry : valueTexts.entrySet()) {
			configFile.write(configFile.readWith(entry.getKey(), entry.getValue()));
		}
		for (String field : List.of("events.chat", "events.joinLeave", "events.serverState")) {
			configFile.write(configFile.readWith(field, "false"));
		}
		configFile.write(configFile.readWith("playerHeads.ownerId", "42"));
		configFile.write(configFile.readWith("playerHeads.enabled", "true"));

		assertEquals(new ChatFerryConfig(
			false,
			AccountType.USER,
			new AccountConfig("http://10.0.0.1:8081", "OTHER_BOT"),
			new AccountConfig("http://10.0.0.2:8081/tdlight", "OTHER_USER"),
			-100123,
			7,
			"ru_ru",
			5,
			new ChatFerryConfig.Events(false, false, false),
			new PlayerHeadsConfig(true, 42)
		), configFile.read());
	}

	@Test
	void refusedValueLeavesFileUntouched() throws Exception {
		Files.writeString(path, "{\"chatId\": -100123}");

		assertThrows(InvalidConfigException.class, () -> configFile.readWith("chatId", "0"));

		assertEquals("{\"chatId\": -100123}", Files.readString(path));
	}

	@Test
	void userAccountNeedsOwnApiServerAndToken() throws Exception {
		Files.writeString(path, "{\"chatId\": -100123, \"accountType\": \"user\"}");
		assertRefused("chatferry.config.api_url_missing");
		Files.writeString(path, "{\"chatId\": -100123, \"accountType\": \"user\", \"user\": {\"apiUrl\": \"https://api.telegram.org\"}}");
		assertRefused("chatferry.config.cloud_rejects_users");
		Files.writeString(path, "{\"chatId\": -100123, \"accountType\": \"user\", \"user\": {\"apiUrl\": \"http://10.0.0.1:8081\"}}");
		assertRefused("chatferry.config.token_missing");
		environment.put("CHATFERRY_USER_TOKEN", "2:userSecret");
		assertEquals("http://10.0.0.1:8081", configFile.read().activeAccount().apiUrl());
	}

	@Test
	void turnedOffBridgeNeedsNeitherChatNorToken() throws Exception {
		environment.clear();
		Files.writeString(path, "{\"enabled\": false}");
		assertFalse(configFile.read().isEnabled());
		assertThrows(InvalidConfigException.class, () -> configFile.readWith("enabled", "true"));
	}

	@Test
	void rejectsUnknownAndMistypedFields() throws Exception {
		assertRefused("{\"chatId\": 1, \"apiUrl\": \"http://10.0.0.1\"}", "chatferry.config.unknown_field");
		assertRefused("{\"chatId\": 1.5}", "chatferry.config.not_whole_number");
		assertRefused("{\"chatId\": 1, \"events\": null}", "chatferry.config.not_object");
		assertRefused("{\"chatId\": 1, \"events\": {\"chat\": \"true\"}}", "chatferry.config.not_boolean");
		assertRefused("{\"chatId\": 1, \"language\": 5}", "chatferry.config.not_text");
		assertRefused("{\"chatId\": 1, \"accountType\": \"admin\"}", "chatferry.config.unknown_account_type");
		assertRefused("{\"chatId\": 1, \"language\": \"xx_xx\"}", "chatferry.config.unknown_language");
		assertRefused("{\"chatId\": 1, \"rateLimitPerMinute\": 0}", "chatferry.config.rate_limit_too_low");
		assertRefused("{\"chatId\": 1, \"playerHeads\": {\"enabled\": true}}", "chatferry.config.heads_owner_missing");
		assertRefused("{\"chatId\": 1", "chatferry.config.unreadable");
		assertRefused("[]", "chatferry.config.not_object");
	}

	@Test
	void rejectsAddressesThatCannotBeRequested() {
		for (String apiUrl : List.of("api.telegram.org", "ftp://host", "http://", "http://host:99999", "http://ho st", "http://name:password@host", "http://host?key=1")) {
			InvalidConfigException exception = assertThrows(InvalidConfigException.class, () -> configFile.readWith("bot.apiUrl", apiUrl), apiUrl);
			assertEquals("chatferry.config.api_url_malformed", exception.reason().key(), apiUrl);
		}
	}

	@Test
	void neverRepeatsTokenInRefusal() throws Exception {
		Files.writeString(path, "{\"chatId\": 1}");
		InvalidConfigException tokenInsteadOfName = assertThrows(InvalidConfigException.class, () -> configFile.readWith("bot.tokenEnvironmentVariable", BOT_TOKEN));
		assertFalse(tokenInsteadOfName.getMessage().contains(BOT_TOKEN));

		environment.put("CHATFERRY_TOKEN", BOT_TOKEN + " with spaces");
		InvalidConfigException malformedToken = assertThrows(InvalidConfigException.class, configFile::read);
		assertEquals("chatferry.config.token_malformed", malformedToken.reason().key());
		assertFalse(malformedToken.getMessage().contains(BOT_TOKEN));
	}

	private void assertRefused(String json, String reasonKey) throws IOException {
		Files.writeString(path, json);
		assertRefused(reasonKey);
	}

	private void assertRefused(String reasonKey) {
		assertEquals(reasonKey, assertThrows(InvalidConfigException.class, configFile::read).reason().key());
	}
}
