package dev.senzifox.chatferry.head;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class SkinTexture {
	static final String STEVE_ID = "1a4af718455d4aab528e7a61f86fa25e6a369d1768dcb13f7df319a713eb810b";

	private static final Pattern MOJANG_TEXTURE_URL = Pattern.compile("https?://textures\\.minecraft\\.net/texture/([0-9a-f]+)");

	private SkinTexture() {
	}

	static String idOf(GameProfile profile) {
		return profile.properties().get("textures").stream().findFirst()
			.map(Property::value)
			.map(SkinTexture::parseId)
			.orElse(STEVE_ID);
	}

	static String parseId(String encodedTextures) {
		try {
			String json = new String(Base64.getDecoder().decode(encodedTextures), StandardCharsets.UTF_8);
			String url = JsonParser.parseString(json).getAsJsonObject()
				.getAsJsonObject("textures")
				.getAsJsonObject("SKIN")
				.get("url").getAsString();
			Matcher matcher = MOJANG_TEXTURE_URL.matcher(url);
			return matcher.matches() ? matcher.group(1) : STEVE_ID;
		} catch (JsonParseException | IllegalArgumentException | IllegalStateException | NullPointerException | ClassCastException exception) {
			return STEVE_ID;
		}
	}
}
