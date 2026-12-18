package dev.senzifox.chatferry.command;

import dev.senzifox.chatferry.ChatFerry;
import dev.senzifox.chatferry.format.TelegramHtml;
import dev.senzifox.chatferry.translation.Phrasebook;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class TelegramCommands {
	private static final long SERVER_RESPONSE_TIMEOUT_SECONDS = 5;

	private final MinecraftServer server;
	private final Phrasebook phrasebook;
	private final Consumer<String> reply;
	private final String botUsername;

	public TelegramCommands(MinecraftServer server, Phrasebook phrasebook, Consumer<String> reply, String botUsername) {
		this.server = server;
		this.phrasebook = phrasebook;
		this.reply = reply;
		this.botUsername = botUsername;
	}

	public void execute(String text) throws InterruptedException {
		String name = CommandParser.parseName(text, botUsername).orElse("");
		if (name.equals("list") || name.equals("online")) {
			reply.accept(onlinePlayers());
		}
	}

	private String onlinePlayers() throws InterruptedException {
		OnlineSnapshot snapshot;
		try {
			snapshot = server.submit(() -> new OnlineSnapshot(
				server.getPlayerList().getPlayers().stream()
					.map(ServerPlayer::getDisplayName)
					.map(Component::getString)
					.sorted(String.CASE_INSENSITIVE_ORDER)
					.toList(),
				server.getPlayerList().getMaxPlayers()
			)).get(SERVER_RESPONSE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
		} catch (ExecutionException | TimeoutException exception) {
			ChatFerry.LOGGER.warn("Cannot list online players: {}", exception.toString());
			return phrasebook.html("chatferry.telegram.list.unavailable");
		}

		if (snapshot.names().isEmpty()) {
			return phrasebook.html("chatferry.telegram.list.empty");
		}
		String names = String.join(", ", snapshot.names().stream().map(TelegramHtml::escape).toList());
		return phrasebook.html("chatferry.telegram.list", String.valueOf(snapshot.names().size()), String.valueOf(snapshot.maxPlayers()), names);
	}

	private record OnlineSnapshot(List<String> names, int maxPlayers) {
	}
}
