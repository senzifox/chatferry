package dev.senzifox.chatferry.head;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class HeadImageTest {
	private static final int FACE = 0xFF112233;
	private static final int HAT = 0xFFAABBCC;

	@Test
	void drawsHatOverFace() throws IOException {
		BufferedImage skin = skin(64);
		skin.setRGB(40, 8, HAT);
		BufferedImage head = render(skin);
		assertEquals(HeadImage.EMOJI_SIZE, head.getWidth());
		assertEquals(HeadImage.EMOJI_SIZE, head.getHeight());
		assertEquals(HAT, head.getRGB(2, 2));
		assertEquals(FACE, head.getRGB(50, 50));
		assertEquals(0, head.getRGB(0, 0) >>> 24);
	}

	@Test
	void ignoresSolidHatOfLegacySkin() throws IOException {
		BufferedImage skin = skin(32);
		fill(skin, 40, HAT);
		assertEquals(FACE, render(skin).getRGB(50, 50));
	}

	@Test
	void refusesUnknownImages() {
		assertThrows(IOException.class, () -> HeadImage.fromSkin(new byte[] {1, 2, 3}));
		assertThrows(IOException.class, () -> HeadImage.fromSkin(png(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB))));
	}

	private static BufferedImage skin(int height) {
		BufferedImage skin = new BufferedImage(64, height, BufferedImage.TYPE_INT_ARGB);
		fill(skin, 8, FACE);
		return skin;
	}

	private static void fill(BufferedImage skin, int left, int color) {
		for (int y = 8; y < 16; y++) {
			for (int x = left; x < left + 8; x++) {
				skin.setRGB(x, y, color);
			}
		}
	}

	private static BufferedImage render(BufferedImage skin) throws IOException {
		return ImageIO.read(new ByteArrayInputStream(HeadImage.fromSkin(png(skin))));
	}

	private static byte[] png(BufferedImage image) throws IOException {
		ByteArrayOutputStream png = new ByteArrayOutputStream();
		ImageIO.write(image, "png", png);
		return png.toByteArray();
	}
}
