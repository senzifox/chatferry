package dev.senzifox.chatferry.head;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HeadEmojiStoreTest {
	@TempDir
	Path directory;

	@Test
	void remembersEmojiAfterRestart() {
		Path path = directory.resolve("heads.json");
		new HeadEmojiStore(path).save("texture", "42");
		assertEquals(Optional.of("42"), new HeadEmojiStore(path).find("texture"));
	}

	@Test
	void forgetsOnlyMissingEmoji() {
		Path path = directory.resolve("heads.json");
		HeadEmojiStore store = new HeadEmojiStore(path);
		store.save("stale", "42");
		store.save("alive", "43");
		store.forget(Set.of("42"));
		assertEquals(Optional.empty(), new HeadEmojiStore(path).find("stale"));
		assertEquals(Optional.of("43"), new HeadEmojiStore(path).find("alive"));
	}

	@Test
	void failedSaveKeepsPreviousFile() throws Exception {
		Path path = directory.resolve("heads.json");
		HeadEmojiStore store = new HeadEmojiStore(path);
		store.save("texture", "42");
		Files.createDirectory(directory.resolve("heads.json.tmp"));
		store.save("other", "43");
		assertEquals(Optional.of("42"), new HeadEmojiStore(path).find("texture"));
		assertEquals(Optional.empty(), new HeadEmojiStore(path).find("other"));
	}

	@Test
	void startsEmptyWhenFileIsBroken() throws Exception {
		Path path = directory.resolve("heads.json");
		Files.writeString(path, "{broken");
		assertEquals(Optional.empty(), new HeadEmojiStore(path).find("texture"));
	}
}
