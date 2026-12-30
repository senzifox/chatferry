package dev.senzifox.chatferry.head;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

final class SkinDownloader {
	private static final Duration TIMEOUT = Duration.ofSeconds(10);
	private static final int OK = 200;

	private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

	byte[] download(String textureId) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create("https://textures.minecraft.net/texture/" + textureId)).timeout(TIMEOUT).build();
		HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
		if (response.statusCode() != OK) {
			throw new IOException("skin server answered HTTP " + response.statusCode());
		}
		return response.body();
	}
}
