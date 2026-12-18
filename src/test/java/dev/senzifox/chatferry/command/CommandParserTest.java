package dev.senzifox.chatferry.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class CommandParserTest {
	@Test
	void parsesPlainCommand() {
		assertEquals(Optional.of("list"), CommandParser.parseName("/LIST please", "FerryBot"));
	}

	@Test
	void parsesCommandAddressedToThisBot() {
		assertEquals(Optional.of("list"), CommandParser.parseName("/list@ferrybot", "FerryBot"));
	}

	@Test
	void ignoresCommandAddressedToOtherBot() {
		assertEquals(Optional.empty(), CommandParser.parseName("/list@OtherBot", "FerryBot"));
	}

	@Test
	void ignoresPlainText() {
		assertEquals(Optional.empty(), CommandParser.parseName("list", "FerryBot"));
	}
}
