package dev.senzifox.chatferry.lifecycle;

import dev.senzifox.chatferry.format.TelegramHtml;
import dev.senzifox.chatferry.head.PlayerHeads;
import dev.senzifox.chatferry.translation.Phrasebook;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;

public final class LineFormat {
	private final Phrasebook phrasebook;
	private final Optional<PlayerHeads> heads;

	LineFormat(Phrasebook phrasebook, Optional<PlayerHeads> heads) {
		this.phrasebook = phrasebook;
		this.heads = heads;
	}

	public String html(String key, String... htmlArguments) {
		return phrasebook.html(key, htmlArguments);
	}

	public String playerHtml(ServerPlayer player) {
		String name = TelegramHtml.bold(player.getDisplayName().getString());
		return heads.flatMap(playerHeads -> playerHeads.findEmojiId(player))
			.map(emojiId -> TelegramHtml.customEmoji(emojiId) + " " + name)
			.orElse(name);
	}
}
