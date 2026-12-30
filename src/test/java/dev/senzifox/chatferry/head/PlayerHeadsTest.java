package dev.senzifox.chatferry.head;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlayerHeadsTest {
	private static final Duration PATIENCE = Duration.ofSeconds(5);

	@TempDir
	Path directory;

	private FakeTelegram telegram;
	private HeadEmojiStore store;
	private PlayerHeads heads;
	private Thread headsThread;

	@BeforeEach
	void createHeads() throws IOException {
		telegram = new FakeTelegram();
		store = new HeadEmojiStore(directory.resolve("heads.json"));
		heads = telegram.createHeads(store);
	}

	@AfterEach
	void stop() throws InterruptedException {
		if (headsThread != null) {
			headsThread.interrupt();
			headsThread.join();
		}
		telegram.close();
	}

	@Test
	void unusableSkinsAreRequestedOnceAndDoNotHoldUpOthers() throws InterruptedException {
		start();
		for (String unusableSkin : List.of(FakeTelegram.MISSING_SKIN, FakeTelegram.BROKEN_SKIN)) {
			heads.findEmojiId(unusableSkin);
		}
		waitForHead("alex");
		for (String unusableSkin : List.of(FakeTelegram.MISSING_SKIN, FakeTelegram.BROKEN_SKIN)) {
			heads.findEmojiId(unusableSkin);
		}
		waitForHead("steve");
		assertEquals(List.of(FakeTelegram.MISSING_SKIN, FakeTelegram.BROKEN_SKIN, "alex", "steve"), telegram.requestedSkins);
	}

	@Test
	void queuedHeadIsUploadedOnceWhenOtherHeadsAreForgotten() throws InterruptedException {
		heads.findEmojiId("alex");
		heads.recreate(Set.of("deleted"));
		heads.findEmojiId("alex");
		heads.findEmojiId("steve");
		start();
		waitForHead("steve");
		assertEquals(List.of("emoji1", "emoji2"), telegram.emojiIds);
	}

	@Test
	void forgottenHeadIsUploadedAgain() throws InterruptedException {
		start();
		waitForHead("alex");
		heads.recreate(Set.of("emoji1"));
		waitForHead("alex");
		assertEquals(Optional.of("emoji2"), heads.findEmojiId("alex"));
	}

	@Test
	void lostAnswerNeitherRepeatsUploadNorLosesHead() throws InterruptedException {
		start();
		for (String textureId : List.of("creates-set", "extends-set")) {
			telegram.losesNextUploadAnswer = true;
			waitForHead(textureId);
		}
		assertEquals(List.of("emoji1", "emoji2"), telegram.emojiIds);
		assertEquals(Optional.of("emoji1"), heads.findEmojiId("creates-set"));
		assertEquals(Optional.of("emoji2"), heads.findEmojiId("extends-set"));
	}

	@Test
	void refusedHeadWaitsForPermissionToTryAgain() throws InterruptedException {
		telegram.refusesUploads = true;
		start();
		heads.findEmojiId("alex");
		waitUntil(() -> heads.failure().isPresent());
		telegram.refusesUploads = false;
		waitForHead("steve");
		assertEquals(Optional.empty(), heads.findEmojiId("alex"));
		assertEquals(List.of("alex", "steve"), telegram.requestedSkins);

		heads.allowRefusedAgain();
		waitForHead("alex");
	}

	private void start() {
		headsThread = Thread.ofVirtual().start(() -> {
			try {
				heads.run("ferry_bot");
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
		});
	}

	private void waitForHead(String textureId) throws InterruptedException {
		waitUntil(() -> heads.findEmojiId(textureId).isPresent());
	}

	private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
		Instant deadline = Instant.now().plus(PATIENCE);
		while (!condition.getAsBoolean()) {
			assertTrue(Instant.now().isBefore(deadline), "timed out");
			Thread.sleep(10);
		}
	}
}
