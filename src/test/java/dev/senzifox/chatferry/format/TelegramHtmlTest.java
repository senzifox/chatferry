package dev.senzifox.chatferry.format;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

class TelegramHtmlTest {
	@Test
	void escapesMarkupCharacters() {
		assertEquals("a &lt;b&gt; &amp; c", TelegramHtml.escape("a <b> & c"));
	}

	@Test
	void boldEscapesItsContent() {
		assertEquals("<b>&lt;Steve&gt;</b>", TelegramHtml.bold("<Steve>"));
	}

	@Test
	void removesOnlyCustomEmoji() {
		String html = TelegramHtml.customEmoji("42") + " " + TelegramHtml.bold("Steve") + ": hi\n" + TelegramHtml.customEmoji("7") + " " + TelegramHtml.bold("Alex");
		assertEquals(Set.of("42", "7"), TelegramHtml.findCustomEmojiIds(html));
		assertEquals("<b>Steve</b>: hi\n<b>Alex</b>", TelegramHtml.removeCustomEmoji(html));
	}
}
