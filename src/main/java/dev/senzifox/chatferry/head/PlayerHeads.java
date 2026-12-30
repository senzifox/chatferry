package dev.senzifox.chatferry.head;

import dev.senzifox.chatferry.ChatFerry;
import dev.senzifox.chatferry.telegram.Backoff;
import dev.senzifox.chatferry.telegram.api.Sticker;
import dev.senzifox.chatferry.telegram.api.StickerSet;
import dev.senzifox.chatferry.telegram.api.TelegramApiException;
import dev.senzifox.chatferry.telegram.api.TelegramClient;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerHeads {
	private static final int SET_CAPACITY = 200;
	private static final int MAX_ATTEMPTS = 5;

	private final TelegramClient client;
	private final long ownerId;
	private final HeadEmojiStore store;
	private final SkinDownloader skins;
	private final BlockingQueue<String> queue = new LinkedBlockingQueue<>();
	private final Set<String> pendingTextureIds = ConcurrentHashMap.newKeySet();
	private final Set<String> refusedTextureIds = ConcurrentHashMap.newKeySet();
	private volatile String failure;
	private int setNumber = 1;

	public PlayerHeads(TelegramClient client, long ownerId, HeadEmojiStore store) {
		this(client, ownerId, store, new SkinDownloader(SkinDownloader.MOJANG_URL_PREFIX));
	}

	PlayerHeads(TelegramClient client, long ownerId, HeadEmojiStore store, SkinDownloader skins) {
		this.client = client;
		this.ownerId = ownerId;
		this.store = store;
		this.skins = skins;
	}

	public Optional<String> findEmojiId(ServerPlayer player) {
		return findEmojiId(SkinTexture.idOf(player.getGameProfile()));
	}

	public void recreate(Set<String> emojiIds) {
		store.forget(emojiIds);
	}

	public void allowRefusedAgain() {
		refusedTextureIds.clear();
		failure = null;
	}

	public Optional<String> failure() {
		return Optional.ofNullable(failure);
	}

	public void run(String botUsername) throws InterruptedException {
		while (true) {
			String textureId = queue.take();
			try {
				if (store.find(textureId).isEmpty()) {
					store.save(textureId, createEmoji(textureId, botUsername));
					failure = null;
				}
			} catch (IOException exception) {
				failure = exception.getMessage();
				ChatFerry.LOGGER.warn("Cannot create a player head: {}", exception.getMessage());
				if (isRefusal(exception)) {
					refusedTextureIds.add(textureId);
				}
			} finally {
				pendingTextureIds.remove(textureId);
			}
		}
	}

	Optional<String> findEmojiId(String textureId) {
		Optional<String> emojiId = store.find(textureId);
		if (emojiId.isEmpty() && !refusedTextureIds.contains(textureId) && pendingTextureIds.add(textureId)) {
			queue.add(textureId);
		}
		return emojiId;
	}

	private String createEmoji(String textureId, String botUsername) throws IOException, InterruptedException {
		byte[] head = HeadImage.fromSkin(retry(() -> skins.download(textureId)));
		while (true) {
			String setName = "chatferry_heads_" + setNumber + "_by_" + botUsername;
			Optional<StickerSet> existingSet = retry(() -> client.findStickerSet(setName));
			List<Sticker> knownStickers = existingSet.map(StickerSet::stickers).orElse(List.of());
			if (knownStickers.size() >= SET_CAPACITY) {
				setNumber++;
				continue;
			}
			try {
				retry(() -> uploadUnlessPresent(setName, knownStickers, head));
			} catch (TelegramApiException exception) {
				if (existingSet.isEmpty() || !exception.isStickerSetMissing()) {
					throw exception;
				}
				setNumber++;
				continue;
			}
			return findNewEmojiId(retry(() -> client.findStickerSet(setName)), knownStickers)
				.orElseThrow(() -> new IOException("Telegram did not return the new emoji"));
		}
	}

	private String uploadUnlessPresent(String setName, List<Sticker> knownStickers, byte[] head) throws IOException, InterruptedException {
		Optional<StickerSet> currentSet = client.findStickerSet(setName);
		if (findNewEmojiId(currentSet, knownStickers).isPresent()) {
			return setName;
		}
		if (currentSet.isPresent()) {
			client.addEmoji(ownerId, setName, head);
		} else {
			client.createEmojiSet(ownerId, setName, "ChatFerry heads " + setNumber, head);
		}
		return setName;
	}

	private static Optional<String> findNewEmojiId(Optional<StickerSet> updatedSet, List<Sticker> knownStickers) {
		Set<Sticker> known = new HashSet<>(knownStickers);
		return updatedSet.map(StickerSet::stickers).orElse(List.of()).stream()
			.filter(sticker -> !known.contains(sticker))
			.map(Sticker::customEmojiId)
			.reduce((earlier, later) -> later);
	}

	private static <T> T retry(Request<T> request) throws IOException, InterruptedException {
		Backoff backoff = new Backoff();
		for (int attempt = 1; ; attempt++) {
			try {
				return request.send();
			} catch (IOException exception) {
				if (attempt == MAX_ATTEMPTS || isRefusal(exception)) {
					throw exception;
				}
				Thread.sleep(exception instanceof TelegramApiException apiException
					? apiException.retryAfter().orElseGet(backoff::next)
					: backoff.next());
			}
		}
	}

	private static boolean isRefusal(IOException exception) {
		return exception instanceof UnusableSkinException
			|| exception instanceof TelegramApiException apiException && apiException.isRejectedRequest();
	}

	@FunctionalInterface
	private interface Request<T> {
		T send() throws IOException, InterruptedException;
	}
}
