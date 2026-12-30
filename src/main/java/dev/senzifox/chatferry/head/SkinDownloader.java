package dev.senzifox.chatferry.head;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

final class SkinDownloader {
	static final String MOJANG_URL_PREFIX = "https://textures.minecraft.net/texture/";

	private static final Duration TIMEOUT = Duration.ofSeconds(10);
	private static final int OK = 200;
	private static final int REQUEST_TIMEOUT = 408;
	private static final int TOO_MANY_REQUESTS = 429;

	private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
	private final String urlPrefix;

	SkinDownloader(String urlPrefix) {
		this.urlPrefix = urlPrefix;
	}

	byte[] download(String textureId) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(urlPrefix + textureId)).timeout(TIMEOUT).build();
		HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
		if (response.statusCode() != OK) {
			String reason = "skin server answered HTTP " + response.statusCode();
			throw isPermanentFailure(response.statusCode()) ? new UnusableSkinException(reason) : new IOException(reason);
		}
		return response.body();
	}

	private static boolean isPermanentFailure(int statusCode) {
		return statusCode >= 400 && statusCode < 500 && statusCode != REQUEST_TIMEOUT && statusCode != TOO_MANY_REQUESTS;
	}
}
