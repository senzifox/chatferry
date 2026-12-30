package dev.senzifox.chatferry.command;

import dev.senzifox.chatferry.ChatFerry;
import dev.senzifox.chatferry.lifecycle.ChangeReply;
import dev.senzifox.chatferry.translation.Phrase;
import dev.senzifox.chatferry.translation.Phrasebook;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class CommandReply implements ChangeReply {
	private final CommandSourceStack source;

	CommandReply(CommandSourceStack source) {
		this.source = source;
	}

	static Phrasebook phrasebookOf(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		return player == null ? Phrasebook.ENGLISH : Phrasebook.load(player.clientInformation().language());
	}

	@Override
	public void inform(Phrase phrase) {
		source.sendSystemMessage(Component.literal(phrasebookOf(source).text(phrase)));
		logUnlessConsoleSees(Phrasebook.ENGLISH.text(phrase));
	}

	@Override
	public void refuse(Phrase reason) {
		source.sendFailure(Component.literal(refusal(reason, phrasebookOf(source))));
		logUnlessConsoleSees(refusal(reason, Phrasebook.ENGLISH));
	}

	private void logUnlessConsoleSees(String englishText) {
		if (source.getPlayer() != null || !ServerConsole.hasSent(source)) {
			ChatFerry.LOGGER.info("{}: {}", source.getTextName(), englishText);
		}
	}

	private static String refusal(Phrase reason, Phrasebook phrasebook) {
		return phrasebook.text(new Phrase("chatferry.command.refused", phrasebook.text(reason)));
	}
}
