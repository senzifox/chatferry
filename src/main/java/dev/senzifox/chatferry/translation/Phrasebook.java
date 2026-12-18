package dev.senzifox.chatferry.translation;

import com.google.gson.JsonParser;
import dev.senzifox.chatferry.ChatFerry;
import dev.senzifox.chatferry.format.TelegramHtml;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class Phrasebook {
	private static final String FALLBACK_LANGUAGE = "en_us";

	private final Map<String, String> phrases;

	Phrasebook(Map<String, String> phrases) {
		this.phrases = phrases;
	}

	public static Phrasebook load(String language) {
		Map<String, String> phrases = new HashMap<>(readLanguage(FALLBACK_LANGUAGE));
		if (!language.equals(FALLBACK_LANGUAGE)) {
			Map<String, String> requested = readLanguage(language);
			if (requested.isEmpty()) {
				ChatFerry.LOGGER.warn("No phrases for language {}, using {}", language, FALLBACK_LANGUAGE);
			}
			phrases.putAll(requested);
		}
		return new Phrasebook(phrases);
	}

	public String html(String key, String... htmlArguments) {
		String template = TelegramHtml.escape(phrases.getOrDefault(key, key));
		return String.format(template, (Object[]) htmlArguments);
	}

	private static Map<String, String> readLanguage(String language) {
		Map<String, String> phrases = new HashMap<>();
		try (InputStream stream = Phrasebook.class.getResourceAsStream("/assets/" + ChatFerry.MOD_ID + "/lang/" + language + ".json")) {
			if (stream == null) {
				return phrases;
			}
			try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
				JsonParser.parseReader(reader).getAsJsonObject().entrySet()
					.forEach(entry -> phrases.put(entry.getKey(), entry.getValue().getAsString()));
			}
		} catch (IOException exception) {
			ChatFerry.LOGGER.warn("Cannot read phrases for language {}: {}", language, exception.getMessage());
		}
		return phrases;
	}
}
