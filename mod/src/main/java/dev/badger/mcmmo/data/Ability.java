package dev.badger.mcmmo.data;

import com.google.gson.JsonObject;

/** An active ability: armed by the player, on a cooldown, lasting a scaling number of seconds. */
public record Ability(String id, String name, String origin, int unlockedAt, String trigger,
                      String durationFormula, Double durationMax, int cooldownSeconds,
                      String effect) {
    static Ability read(JsonObject o) {
        JsonObject duration = Json.obj(o, "duration");
        return new Ability(
                o.get("id").getAsString(),
                Json.str(o, "name", o.get("id").getAsString()),
                Json.str(o, "origin", "new"),
                (int) Json.num(o, "unlocked_at", 0),
                Json.str(o, "trigger", ""),
                duration == null ? "" : Json.str(duration, "formula", ""),
                duration == null ? null : Json.doubleOrNull(duration, "max"),
                (int) Json.num(o, "cooldown_seconds", 0),
                Json.str(o, "effect", "")
        );
    }
}
