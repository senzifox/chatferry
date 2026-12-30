package dev.senzifox.chatferry.head;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

final class HeadImage {
	static final int EMOJI_SIZE = 100;

	private static final int SKIN_WIDTH = 64;
	private static final int LEGACY_SKIN_HEIGHT = 32;
	private static final int FACE_SIZE = 8;
	private static final int FACE_X = 8;
	private static final int HAT_X = 40;
	private static final int FACE_Y = 8;
	private static final int SCALE = EMOJI_SIZE / FACE_SIZE;
	private static final int MARGIN = (EMOJI_SIZE - FACE_SIZE * SCALE) / 2;
	private static final int OPAQUE = 0xFF;

	private HeadImage() {
	}

	static byte[] fromSkin(byte[] skinPng) throws IOException {
		BufferedImage skin = decode(skinPng);
		boolean hasHat = skin.getHeight() > LEGACY_SKIN_HEIGHT || !isHatSolid(skin);
		BufferedImage head = new BufferedImage(EMOJI_SIZE, EMOJI_SIZE, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < FACE_SIZE * SCALE; y++) {
			for (int x = 0; x < FACE_SIZE * SCALE; x++) {
				int face = skin.getRGB(FACE_X + x / SCALE, FACE_Y + y / SCALE);
				int hat = hasHat ? skin.getRGB(HAT_X + x / SCALE, FACE_Y + y / SCALE) : 0;
				head.setRGB(MARGIN + x, MARGIN + y, blend(hat, face));
			}
		}
		ByteArrayOutputStream png = new ByteArrayOutputStream();
		ImageIO.write(head, "png", png);
		return png.toByteArray();
	}

	private static BufferedImage decode(byte[] skinPng) throws UnusableSkinException {
		try {
			BufferedImage skin = ImageIO.read(new ByteArrayInputStream(skinPng));
			if (skin != null && skin.getWidth() == SKIN_WIDTH && skin.getHeight() >= LEGACY_SKIN_HEIGHT) {
				return skin;
			}
		} catch (IOException exception) {
			throw new UnusableSkinException("skin cannot be decoded: " + exception.getMessage());
		}
		throw new UnusableSkinException("skin has an unknown format");
	}

	private static boolean isHatSolid(BufferedImage skin) {
		for (int y = 0; y < FACE_SIZE; y++) {
			for (int x = 0; x < FACE_SIZE; x++) {
				if (skin.getRGB(HAT_X + x, FACE_Y + y) >>> 24 != OPAQUE) {
					return false;
				}
			}
		}
		return true;
	}

	private static int blend(int hat, int face) {
		int hatAlpha = hat >>> 24;
		int blended = OPAQUE << 24;
		for (int shift = 0; shift <= 16; shift += 8) {
			int hatChannel = hat >>> shift & 0xFF;
			int faceChannel = face >>> shift & 0xFF;
			blended |= (hatChannel * hatAlpha + faceChannel * (OPAQUE - hatAlpha)) / OPAQUE << shift;
		}
		return blended;
	}
}
