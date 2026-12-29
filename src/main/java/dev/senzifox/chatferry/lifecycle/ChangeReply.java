package dev.senzifox.chatferry.lifecycle;

import dev.senzifox.chatferry.translation.Phrase;

public interface ChangeReply {
	void inform(Phrase phrase);

	void refuse(Phrase phrase);
}
