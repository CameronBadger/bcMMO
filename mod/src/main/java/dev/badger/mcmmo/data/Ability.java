package dev.badger.mcmmo.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An active ability: armed by the player, on a cooldown, lasting a scaling number of seconds.
 *
 * <p>The duration is written twice in the skill file, once as a formula for a human to read and
 * once as the three plain numbers the code works from. The formula is the documentation; the
 * numbers are what runs, so there is no expression parser anywhere in the mod.
 *
 * <p>Everything that differs between one ability and the next is read from the data rather than
 * written into a class per ability: which tool arms it, how far a splash reaches, how much of a
 * blow it passes on, how many blocks it may take. {@link #number(String, double)} reaches any
 * plain number sitting on the ability, the same way a perk's extras work, so adding a knob to an
 * ability means editing one JSON file and nothing else.
 */
public record Ability(String id, String name, String origin, int unlockedAt, String trigger,
                      String tool, int armSeconds, String durationFormula, double baseSeconds,
                      double secondsPerLevels, double levelsCountedMax, Double durationMax,
                      int cooldownSeconds, int effectLevel, String effect,
                      Map<String, Double> numbers, Map<String, Double> targetsByMaterial,
                      boolean convertsDirtToGrass, Perk blockBudget) {

    static Ability read(JsonObject o) {
        JsonObject duration = Json.obj(o, "duration");

        // Any plain number sitting directly on the ability that is not part of its shape. Keys
        // beginning with an underscore are notes for a reader and are skipped, which is how the
        // long arithmetic comments beside the effect levels stay out of the code's way.
        Map<String, Double> numbers = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : o.entrySet()) {
            String key = entry.getKey();
            if (Json.isNote(key) || !entry.getValue().isJsonPrimitive()
                    || !entry.getValue().getAsJsonPrimitive().isNumber()) {
                continue;
            }
            numbers.put(key, entry.getValue().getAsDouble());
        }

        Map<String, Double> targets = new LinkedHashMap<>();
        JsonObject byMaterial = Json.obj(o, "targets_by_material");
        if (byMaterial != null) {
            for (Map.Entry<String, JsonElement> entry : byMaterial.entrySet()) {
                if (!Json.isNote(entry.getKey())) {
                    targets.put(entry.getKey(), entry.getValue().getAsDouble());
                }
            }
        }

        // Tree Feller's block budget is a curve with a hard stop, which is exactly a perk's
        // shape. Rather than a second curve reader, it is read as one. The id is supplied here
        // because the data has no reason to carry a name for a number that is not a perk.
        Perk budget = null;
        JsonObject budgetObject = Json.obj(o, "block_budget");
        if (budgetObject != null) {
            JsonObject copy = budgetObject.deepCopy();
            copy.addProperty("id", "block_budget");
            copy.addProperty("name", "Block budget");
            budget = Perk.read(copy);
        }

        return new Ability(
                o.get("id").getAsString(),
                Json.str(o, "name", o.get("id").getAsString()),
                Json.str(o, "origin", "new"),
                (int) Json.num(o, "unlocked_at", 0),
                Json.str(o, "trigger", ""),
                Json.str(o, "tool", ""),
                (int) Json.num(o, "arm_seconds", 4),
                duration == null ? "" : Json.str(duration, "formula", ""),
                duration == null ? 0 : Json.num(duration, "base_seconds", 0),
                duration == null ? 0 : Json.num(duration, "seconds_per_levels", 0),
                duration == null ? 0 : Json.num(duration, "levels_counted_max", 0),
                duration == null ? null : Json.doubleOrNull(duration, "max"),
                (int) Json.num(o, "cooldown_seconds", 0),
                (int) Json.num(o, "effect_level", 0),
                Json.str(o, "effect", ""),
                Map.copyOf(numbers),
                Map.copyOf(targets),
                Json.bool(o, "converts_dirt_to_grass", false),
                budget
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

    /** One of the ability's plain numbers, or the fallback when the data does not carry it. */
    public double number(String key, double fallback) {
        return numbers.getOrDefault(key, fallback);
    }

    /**
     * How many extra enemies a blow may reach, given the weapon's material.
     *
     * <p>The material is the first part of a registered item name: a diamond sword is
     * {@code diamond_sword}. An item the data does not mention falls back to the given number,
     * so a modded weapon is never silently worth nothing.
     */
    public int targetsFor(String itemPath, int fallback) {
        int underscore = itemPath.indexOf('_');
        String material = underscore < 0 ? itemPath : itemPath.substring(0, underscore);
        Double found = targetsByMaterial.get(material);
        return found == null ? fallback : (int) Math.round(found);
    }
}
