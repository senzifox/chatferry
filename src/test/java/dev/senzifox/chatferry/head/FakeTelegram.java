package dev.senzifox.chatferry.head;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.senzifox.chatferry.telegram.api.AccountType;
import dev.senzifox.chatferry.telegram.api.TelegramClient;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;

final class FakeTelegram implements AutoCloseable {
	static final String MISSING_SKIN = "missing";
	static final String BROKEN_SKIN = "broken";

	final List<String> requestedSkins = new CopyOnWriteArrayList<>();
	final List<String> emojiIds = new CopyOnWriteArrayList<>();
	volatile boolean losesNextUploadAnswer;
	volatile boolean refusesUploads;

	private final HttpServer server;

	FakeTelegram() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
		server.createContext("/texture/", this::sendSkin);
		server.createContext("/bot1:test/getStickerSet", this::sendStickerSet);
		server.createContext("/bot1:test/createNewStickerSet", this::acceptUpload);
		server.createContext("/bot1:test/addStickerToSet", this::acceptUpload);
		server.start();
	}

	PlayerHeads createHeads(HeadEmojiStore store) {
		TelegramClient client = new TelegramClient(url(), AccountType.BOT, "1:test");
		return new PlayerHeads(client, 42, store, new SkinDownloader(url() + "/texture/"));
	}

	@Override
	public void close() {
		server.stop(0);
	}

	private String url() {
		return "http://127.0.0.1:" + server.getAddress().getPort();
	}

	private void sendSkin(HttpExchange exchange) throws IOException {
		String textureId = exchange.getRequestURI().getPath().substring("/texture/".length());
		requestedSkins.add(textureId);
		switch (textureId) {
			case MISSING_SKIN -> answer(exchange, 404, new byte[0]);
			case BROKEN_SKIN -> answer(exchange, 200, new byte[] {1, 2, 3});
			default -> answer(exchange, 200, skinPng());
		}
	}

	private void sendStickerSet(HttpExchange exchange) throws IOException {
		if (emojiIds.isEmpty()) {
			refuse(exchange, "STICKERSET_INVALID");
			return;
		}
		String stickers = emojiIds.stream().map(id -> "{\"custom_emoji_id\":\"" + id + "\"}").collect(Collectors.joining(","));
		answer(exchange, 200, "{\"ok\":true,\"result\":{\"stickers\":[" + stickers + "]}}");
	}

	private void acceptUpload(HttpExchange exchange) throws IOException {
		exchange.getRequestBody().readAllBytes();
		if (refusesUploads) {
			refuse(exchange, "PEER_ID_INVALID");
			return;
		}
		if (exchange.getRequestURI().getPath().endsWith("createNewStickerSet") && !emojiIds.isEmpty()) {
			refuse(exchange, "sticker set name is already occupied");
			return;
		}
		emojiIds.add("emoji" + (emojiIds.size() + 1));
		if (losesNextUploadAnswer) {
			losesNextUploadAnswer = false;
			exchange.close();
			return;
		}
		answer(exchange, 200, "{\"ok\":true,\"result\":true}");
	}

	private static void refuse(HttpExchange exchange, String reason) throws IOException {
		answer(exchange, 400, "{\"ok\":false,\"error_code\":400,\"description\":\"Bad Request: " + reason + "\"}");
	}

	private static void answer(HttpExchange exchange, int status, String json) throws IOException {
		answer(exchange, status, json.getBytes(StandardCharsets.UTF_8));
	}

	private static void answer(HttpExchange exchange, int status, byte[] body) throws IOException {
		try (exchange) {
			exchange.getRequestBody().readAllBytes();
			exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
			exchange.getResponseBody().write(body);
		}
	}

	private static byte[] skinPng() throws IOException {
		ByteArrayOutputStream png = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB), "png", png);
		return png.toByteArray();
	}
}
