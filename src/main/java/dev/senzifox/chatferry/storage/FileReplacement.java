package dev.senzifox.chatferry.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class FileReplacement {
	private FileReplacement() {
	}

	public static void write(Path path, String text) throws IOException {
		Path draft = path.resolveSibling(path.getFileName() + ".tmp");
		Files.createDirectories(path.getParent());
		Files.writeString(draft, text, StandardCharsets.UTF_8);
		Files.move(draft, path, StandardCopyOption.REPLACE_EXISTING);
	}
}
