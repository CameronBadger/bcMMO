package dev.badger.mcmmo.data;

import com.google.gson.JsonObject;

/** A one-off unlock at a level: no scaling, it simply arrives. */
public record Milestone(int level, String id, String name, String effect) {
    static Milestone read(JsonObject o) {
        return new Milestone(
                o.get("level").getAsInt(),
                o.get("id").getAsString(),
                Json.str(o, "name", o.get("id").getAsString()),
                Json.str(o, "effect", "")
        );
    }
}
