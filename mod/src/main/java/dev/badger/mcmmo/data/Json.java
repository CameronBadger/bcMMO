package dev.badger.mcmmo.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Small helpers over Gson's tree model.
 *
 * <p>The skill files carry "_comment" and "_verify" keys for human readers. Every reader here
 * ignores a key whose name starts with an underscore, so a note can be added to any object in
 * the data without breaking the mod.
 */
final class Json {
    private Json() {
    }

    static boolean isNote(String key) {
        return key.startsWith("_");
    }

    static JsonObject obj(JsonObject parent, String key) {
        JsonElement e = parent.get(key);
        return e == null || e.isJsonNull() ? null : e.getAsJsonObject();
    }

    static String str(JsonObject parent, String key, String fallback) {
        JsonElement e = parent.get(key);
        return e == null || e.isJsonNull() ? fallback : e.getAsString();
    }

    static double num(JsonObject parent, String key, double fallback) {
        JsonElement e = parent.get(key);
        return e == null || e.isJsonNull() ? fallback : e.getAsDouble();
    }

    static Integer intOrNull(JsonObject parent, String key) {
        JsonElement e = parent.get(key);
        return e == null || e.isJsonNull() ? null : e.getAsInt();
    }

    static Double doubleOrNull(JsonObject parent, String key) {
        JsonElement e = parent.get(key);
        return e == null || e.isJsonNull() ? null : e.getAsDouble();
    }

    static boolean bool(JsonObject parent, String key, boolean fallback) {
        JsonElement e = parent.get(key);
        return e == null || e.isJsonNull() ? fallback : e.getAsBoolean();
    }

    /** Reads a flat map of name to number, skipping note keys. */
    static Map<String, Double> numberMap(JsonObject parent, String key) {
        Map<String, Double> out = new LinkedHashMap<>();
        JsonObject o = obj(parent, key);
        if (o == null) {
            return out;
        }
        for (Map.Entry<String, JsonElement> entry : o.entrySet()) {
            if (isNote(entry.getKey()) || entry.getValue().isJsonNull()) {
                continue;
            }
            out.put(entry.getKey(), entry.getValue().getAsDouble());
        }
        return out;
    }

    /** Reads a flat map of name to text, skipping note keys. */
    static Map<String, String> stringMap(JsonObject parent, String key) {
        Map<String, String> out = new LinkedHashMap<>();
        JsonObject o = obj(parent, key);
        if (o == null) {
            return out;
        }
        for (Map.Entry<String, JsonElement> entry : o.entrySet()) {
            if (isNote(entry.getKey()) || entry.getValue().isJsonNull()) {
                continue;
            }
            out.put(entry.getKey(), entry.getValue().getAsString());
        }
        return out;
    }

    /** Reads a map of name to an object holding one number, skipping note keys. */
    static Map<String, Double> nestedNumberMap(JsonObject parent, String key, String innerKey) {
        Map<String, Double> out = new LinkedHashMap<>();
        JsonObject o = obj(parent, key);
        if (o == null) {
            return out;
        }
        for (Map.Entry<String, JsonElement> entry : o.entrySet()) {
            if (isNote(entry.getKey()) || !entry.getValue().isJsonObject()) {
                continue;
            }
            JsonElement inner = entry.getValue().getAsJsonObject().get(innerKey);
            if (inner != null && !inner.isJsonNull()) {
                out.put(entry.getKey(), inner.getAsDouble());
            }
        }
        return out;
    }
}
