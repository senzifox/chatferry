package dev.senzifox.chatferry.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SequencedMap;

public final class ConfigFields {
	static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private ConfigFields() {
	}

	public static SequencedMap<String, JsonPrimitive> of(ChatFerryConfig config) {
		SequencedMap<String, JsonPrimitive> fields = new LinkedHashMap<>();
		collect("", toJson(config), fields);
		return fields;
	}

	static JsonObject toJson(ChatFerryConfig config) {
		return GSON.toJsonTree(config).getAsJsonObject();
	}

	static void merge(JsonObject target, JsonElement overrides) throws InvalidConfigException {
		merge("", target, requireObject("chatferry.json", overrides));
	}

	static void set(JsonObject config, String field, String valueText) throws InvalidConfigException {
		JsonObject parent = config;
		String key = field;
		int separator;
		while ((separator = key.indexOf('.')) >= 0) {
			parent = requireObject(field, parent.get(key.substring(0, separator)));
			key = key.substring(separator + 1);
		}
		if (!(parent.get(key) instanceof JsonPrimitive current)) {
			throw new InvalidConfigException("chatferry.config.unknown_field", field);
		}
		parent.add(key, parse(field, current, valueText));
	}

	private static void collect(String prefix, JsonObject object, Map<String, JsonPrimitive> fields) {
		for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
			if (entry.getValue() instanceof JsonObject nested) {
				collect(prefix + entry.getKey() + ".", nested, fields);
			} else {
				fields.put(prefix + entry.getKey(), entry.getValue().getAsJsonPrimitive());
			}
		}
	}

	private static void merge(String prefix, JsonObject target, JsonObject overrides) throws InvalidConfigException {
		for (Map.Entry<String, JsonElement> entry : overrides.entrySet()) {
			String field = prefix + entry.getKey();
			switch (target.get(entry.getKey())) {
				case null -> throw new InvalidConfigException("chatferry.config.unknown_field", field);
				case JsonObject nested -> merge(field + ".", nested, requireObject(field, entry.getValue()));
				case JsonElement current -> target.add(entry.getKey(), requireSameType(field, current.getAsJsonPrimitive(), entry.getValue()));
			}
		}
	}

	private static JsonObject requireObject(String field, JsonElement value) throws InvalidConfigException {
		if (value instanceof JsonObject object) {
			return object;
		}
		throw new InvalidConfigException("chatferry.config.not_object", field);
	}

	private static JsonPrimitive requireSameType(String field, JsonPrimitive current, JsonElement value) throws InvalidConfigException {
		boolean hasSameType = value instanceof JsonPrimitive primitive
			&& primitive.isBoolean() == current.isBoolean()
			&& primitive.isNumber() == current.isNumber();
		if (!hasSameType) {
			throw wrongType(field, current);
		}
		return parse(field, current, value.getAsString());
	}

	private static JsonPrimitive parse(String field, JsonPrimitive current, String valueText) throws InvalidConfigException {
		if (current.isBoolean()) {
			return switch (valueText) {
				case "true" -> new JsonPrimitive(true);
				case "false" -> new JsonPrimitive(false);
				default -> throw wrongType(field, current);
			};
		}
		if (current.isNumber()) {
			try {
				return new JsonPrimitive(Long.parseLong(valueText));
			} catch (NumberFormatException exception) {
				throw wrongType(field, current);
			}
		}
		return new JsonPrimitive(valueText);
	}

	private static InvalidConfigException wrongType(String field, JsonPrimitive expected) {
		if (expected.isBoolean()) {
			return new InvalidConfigException("chatferry.config.not_boolean", field);
		}
		return new InvalidConfigException(expected.isNumber() ? "chatferry.config.not_whole_number" : "chatferry.config.not_text", field);
	}
}
