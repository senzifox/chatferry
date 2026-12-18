package dev.senzifox.chatferry.format;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
