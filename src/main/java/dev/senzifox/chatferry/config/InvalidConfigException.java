package dev.senzifox.chatferry.config;

import dev.senzifox.chatferry.translation.Phrase;
import dev.senzifox.chatferry.translation.Phrasebook;

public final class InvalidConfigException extends Exception {
	private final transient Phrase reason;

	public InvalidConfigException(String phraseKey, String... arguments) {
		this(new Phrase(phraseKey, arguments));
	}

	private InvalidConfigException(Phrase reason) {
		super(Phrasebook.ENGLISH.text(reason));
		this.reason = reason;
	}

	public Phrase reason() {
		return reason;
	}
}
