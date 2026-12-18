package dev.senzifox.chatferry.telegram.outbox;

import java.io.IOException;

@FunctionalInterface
public interface MessageSender {
	void send(String html) throws IOException, InterruptedException;
}
