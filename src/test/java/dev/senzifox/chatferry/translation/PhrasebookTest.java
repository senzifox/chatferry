package dev.senzifox.chatferry.translation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PhrasebookTest {
	@Test
	void escapesTemplateButKeepsHtmlArguments() {
		Phrasebook phrasebook = new Phrasebook(Map.of("greeting", "<3 %s"));
		assertEquals("&lt;3 <b>Alex</b>", phrasebook.html("greeting", "<b>Alex</b>"));
	}

	@Test
	void fallsBackToKeyWhenPhraseIsMissing() {
		assertEquals("missing.key", new Phrasebook(Map.of()).html("missing.key"));
	}

	@Test
	void russianPhrasesOverrideEnglish() {
		assertEquals("На сервере никого", Phrasebook.load("ru_ru").html("chatferry.telegram.list.empty"));
	}

	@Test
	void unknownLanguageUsesEnglish() {
		assertEquals("Nobody is online", Phrasebook.load("xx_xx").html("chatferry.telegram.list.empty"));
	}
}
