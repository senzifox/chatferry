package dev.senzifox.chatferry.telegram.api;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class TelegramClient {
	private static final Gson GSON = new GsonBuilder().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
	private static final Duration LONG_POLL_MARGIN = Duration.ofSeconds(10);
	private static final Type USER_TYPE = User.class;
	private static final Type CHAT_LIST_TYPE = JsonElement.class;
	private static final Type MESSAGE_TYPE = Message.class;
	private static final Type UPDATE_LIST_TYPE = TypeToken.getParameterized(List.class, Update.class).getType();

	private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
	private final String methodUrlPrefix;

	public TelegramClient(String apiUrl, AccountType accountType, String token) {
		String baseUrl = apiUrl.endsWith("/") ? apiUrl.substring(0, apiUrl.length() - 1) : apiUrl;
		this.methodUrlPrefix = baseUrl + "/" + accountType.urlPrefix() + token + "/";
	}

	public User getMe() throws IOException, InterruptedException {
		return call("getMe", new JsonObject(), USER_TYPE, REQUEST_TIMEOUT);
	}

	public void loadChats() throws IOException, InterruptedException {
		call("getChats", new JsonObject(), CHAT_LIST_TYPE, REQUEST_TIMEOUT);
	}

	public void sendMessage(long chatId, long topicId, String html) throws IOException, InterruptedException {
		JsonObject body = new JsonObject();
		body.addProperty("chat_id", chatId);
		if (topicId != 0) {
			body.addProperty("message_thread_id", topicId);
		}
		body.addProperty("text", html);
		body.addProperty("parse_mode", "HTML");
		JsonObject linkPreview = new JsonObject();
		linkPreview.addProperty("is_disabled", true);
		body.add("link_preview_options", linkPreview);
		call("sendMessage", body, MESSAGE_TYPE, REQUEST_TIMEOUT);
	}

	public List<Update> getUpdates(long offset, int timeoutSeconds) throws IOException, InterruptedException {
		JsonObject body = new JsonObject();
		body.addProperty("offset", offset);
		body.addProperty("timeout", timeoutSeconds);
		JsonArray allowedUpdates = new JsonArray();
		allowedUpdates.add("message");
		body.add("allowed_updates", allowedUpdates);
		return call("getUpdates", body, UPDATE_LIST_TYPE, Duration.ofSeconds(timeoutSeconds).plus(LONG_POLL_MARGIN));
	}

	private <T> T call(String method, JsonObject body, Type resultType, Duration timeout) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(methodUrlPrefix + method))
			.timeout(timeout)
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
			.build();
		HttpResponse<String> response = send(request);

		ApiResponse<T> parsed;
		try {
			parsed = GSON.fromJson(response.body(), TypeToken.getParameterized(ApiResponse.class, resultType).getType());
		} catch (JsonParseException exception) {
			throw new IOException("unexpected " + method + " response, HTTP " + response.statusCode(), exception);
		}
		if (parsed == null) {
			throw new IOException("empty " + method + " response, HTTP " + response.statusCode());
		}
		if (!parsed.ok()) {
			int errorCode = parsed.errorCode() == null ? response.statusCode() : parsed.errorCode();
			throw new TelegramApiException(errorCode, parsed.description(), parsed.retryAfterSeconds());
		}
		return parsed.result();
	}

	private HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
		try {
			return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		} catch (IOException exception) {
			if (exception.getMessage() != null) {
				throw exception;
			}
			throw new IOException(nameCauses(exception), exception);
		}
	}

	private static String nameCauses(IOException exception) {
		return Stream.<Throwable>iterate(exception, Objects::nonNull, Throwable::getCause)
			.map(cause -> cause.getClass().getSimpleName())
			.distinct()
			.collect(Collectors.joining(", caused by "));
	}
}
