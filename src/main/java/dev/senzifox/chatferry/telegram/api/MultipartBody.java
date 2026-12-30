package dev.senzifox.chatferry.telegram.api;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

final class MultipartBody {
	private final String boundary = UUID.randomUUID().toString();
	private final ByteArrayOutputStream content = new ByteArrayOutputStream();

	MultipartBody addText(String name, String text) {
		write("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + text + "\r\n");
		return this;
	}

	MultipartBody addPng(String name, byte[] image) {
		write("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"; filename=\"" + name + ".png\"\r\nContent-Type: image/png\r\n\r\n");
		content.writeBytes(image);
		write("\r\n");
		return this;
	}

	String contentType() {
		return "multipart/form-data; boundary=" + boundary;
	}

	byte[] toBytes() {
		write("--" + boundary + "--\r\n");
		return content.toByteArray();
	}

	private void write(String text) {
		content.writeBytes(text.getBytes(StandardCharsets.UTF_8));
	}
}
