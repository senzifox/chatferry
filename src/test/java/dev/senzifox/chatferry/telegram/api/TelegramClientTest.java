package dev.senzifox.chatferry.telegram.api;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import org.junit.jupiter.api.Test;

class TelegramClientTest {
	@Test
	void namesTheReasonWhenConnectionIsRefused() throws IOException {
		TelegramClient client = new TelegramClient("http://127.0.0.1:" + findClosedPort(), AccountType.BOT, "1:test");

		IOException exception = assertThrows(IOException.class, client::getMe);

		assertTrue(String.valueOf(exception.getMessage()).contains("ConnectException"), exception.getMessage());
	}

	private static int findClosedPort() throws IOException {
		try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			return socket.getLocalPort();
		}
	}
}
