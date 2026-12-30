package dev.senzifox.chatferry.head;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.senzifox.chatferry.ChatFerry;
import dev.senzifox.chatferry.storage.FileReplacement;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

public final class HeadEmojiStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final TypeToken<Map<String, String>> EMOJI_IDS_TYPE = new TypeToken<>() {
	};

	private final Path path;
	private final Map<String, String> emojiIdByTextureId = new ConcurrentHashMap<>();

	public HeadEmojiStore(Path path) {
		this.path = path;
		if (Files.notExists(path)) {
			return;
		}
		try {
			Map<String, String> saved = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), EMOJI_IDS_TYPE);
			if (saved != null) {
				emojiIdByTextureId.putAll(saved);
			}
		} catch (IOException | JsonParseException | NullPointerException exception) {
			ChatFerry.LOGGER.warn("Cannot read {}, player heads will be created again: {}", path, exception.toString());
		}
	}

	Optional<String> find(String textureId) {
		return Optional.ofNullable(emojiIdByTextureId.get(textureId));
	}

	synchronized void save(String textureId, String emojiId) {
		emojiIdByTextureId.put(textureId, emojiId);
		write();
	}

	synchronized void forget(Set<String> emojiIds) {
		emojiIdByTextureId.values().removeAll(emojiIds);
		write();
	}

	private void write() {
		try {
			FileReplacement.write(path, GSON.toJson(new TreeMap<>(emojiIdByTextureId)) + "\n");
		} catch (IOException exception) {
			ChatFerry.LOGGER.warn("Cannot save {}: {}", path, exception.toString());
		}
	}
}
