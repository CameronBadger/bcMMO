package dev.badger.mcmmo.data;

import com.google.gson.JsonObject;

/**
 * An active ability: armed by the player, on a cooldown, lasting a scaling number of seconds.
 *
 * <p>The duration is written twice in the skill file, once as a formula for a human to read and
 * once as the three plain numbers the code works from. The formula is the documentation; the
 * numbers are what runs, so there is no expression parser anywhere in the mod.
 */
public record Ability(String id, String name, String origin, int unlockedAt, String trigger,
                      int armSeconds, String durationFormula, double baseSeconds,
                      double secondsPerLevels, double levelsCountedMax, Double durationMax,
                      int cooldownSeconds, int effectLevel, String effect) {
    static Ability read(JsonObject o) {
        JsonObject duration = Json.obj(o, "duration");
        return new Ability(
                o.get("id").getAsString(),
                Json.str(o, "name", o.get("id").getAsString()),
                Json.str(o, "origin", "new"),
                (int) Json.num(o, "unlocked_at", 0),
                Json.str(o, "trigger", ""),
                (int) Json.num(o, "arm_seconds", 4),
                duration == null ? "" : Json.str(duration, "formula", ""),
                duration == null ? 0 : Json.num(duration, "base_seconds", 0),
                duration == null ? 0 : Json.num(duration, "seconds_per_levels", 0),
                duration == null ? 0 : Json.num(duration, "levels_counted_max", 0),
                duration == null ? null : Json.doubleOrNull(duration, "max"),
                (int) Json.num(o, "cooldown_seconds", 0),
                (int) Json.num(o, "effect_level", 0),
                Json.str(o, "effect", "")
        );
    }

    /**
     * How long the ability lasts at this level, in whole seconds.
     *
     * <p>Levels past {@code levels_counted_max} add nothing to the duration. That is not a level
     * cap: the level keeps rising and keeps paying elsewhere. It is only this one number that
     * stops growing, because a window long enough to cover the whole cooldown would make the
     * ability permanent, which is a different mechanic.
     */
    public int durationSeconds(int level) {
        double counted = levelsCountedMax > 0 ? Math.min(level, levelsCountedMax) : level;
        double seconds = baseSeconds;
        if (secondsPerLevels > 0) {
            seconds += Math.floor(counted / secondsPerLevels);
        }
        if (durationMax != null) {
            seconds = Math.min(seconds, durationMax);
        }
        return (int) Math.max(0, seconds);
    }
}
