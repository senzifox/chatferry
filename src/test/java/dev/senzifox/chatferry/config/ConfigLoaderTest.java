package dev.senzifox.chatferry.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.senzifox.chatferry.telegram.api.AccountType;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigLoaderTest {
	@TempDir
	Path directory;

	@Test
	void createsDefaultFileAndRefusesToStart() {
		Path file = directory.resolve("chatferry.json");
		assertThrows(InvalidConfigException.class, () -> ConfigLoader.load(file));
		assertTrue(Files.exists(file));
	}

	@Test
	void fillsMissingKeysWithDefaults() throws Exception {
		Path file = directory.resolve("chatferry.json");
		Files.writeString(file, "{\"chatId\": -100123, \"events\": {\"chat\": false}}");
		ChatFerryConfig config = ConfigLoader.load(file);
		assertEquals(-100123, config.chatId());
		assertEquals(ChatFerryConfig.DEFAULT.apiUrl(), config.apiUrl());
		assertEquals(new ChatFerryConfig.Events(false, true, true), config.events());
	}

	@Test
	void userAccountNeedsOwnApiServer() throws Exception {
		Path file = directory.resolve("chatferry.json");
		Files.writeString(file, "{\"chatId\": -100123, \"accountType\": \"user\"}");
		assertThrows(InvalidConfigException.class, () -> ConfigLoader.load(file));
		Files.writeString(file, "{\"chatId\": -100123, \"accountType\": \"user\", \"apiUrl\": \"http://10.0.0.1:8081\"}");
		assertEquals(AccountType.USER, ConfigLoader.load(file).accountType());
	}

	@Test
	void rejectsMissingChatId() throws Exception {
		Path file = directory.resolve("chatferry.json");
		Files.writeString(file, "{\"language\": \"en_us\"}");
		assertThrows(InvalidConfigException.class, () -> ConfigLoader.load(file));
	}
}
