package dev.senzifox.chatferry.head;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SkinTextureTest {
	@Test
	void readsIdFromMojangAddress() {
		assertEquals("abc123", SkinTexture.parseId(encode("{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/abc123\"}}}")));
	}

	@Test
	void readsPlayerProfile() {
		Property textures = new Property("textures", encode("{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/abc123\"}}}"));
		PropertyMap properties = new PropertyMap(ImmutableMultimap.of("textures", textures));
		assertEquals("abc123", SkinTexture.idOf(new GameProfile(UUID.randomUUID(), "Alex", properties)));
		assertEquals(SkinTexture.STEVE_ID, SkinTexture.idOf(new GameProfile(UUID.randomUUID(), "Alex")));
	}

	@Test
	void usesSteveForForeignAddressesAndBrokenProfiles() {
		for (String json : List.of(
			"{\"textures\":{\"SKIN\":{\"url\":\"http://10.0.0.1/texture/abc123\"}}}",
			"{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/../abc\"}}}",
			"{\"textures\":{}}",
			"[]",
			"{broken"
		)) {
			assertEquals(SkinTexture.STEVE_ID, SkinTexture.parseId(encode(json)), json);
		}
		assertEquals(SkinTexture.STEVE_ID, SkinTexture.parseId("не base64"));
	}

	private static String encode(String json) {
		return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
	}
}
