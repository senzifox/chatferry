package dev.senzifox.chatferry.command;

import net.minecraft.commands.CommandSourceStack;

final class ServerConsole {
	private ServerConsole() {
	}

	static boolean hasSent(CommandSourceStack command) {
		return command.source == command.getServer();
	}
}
