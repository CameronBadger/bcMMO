package dev.badger.mcmmo.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One perk of one skill, together with the shape that turns a level into its value.
 *
 * <p>The three shapes are exactly the ones the balance workbench draws, so a number read here
 * and a number read off the chart are the same number by construction:
 *
 * <ul>
 *   <li><b>ranks</b> &mdash; a step function; the value is that of the highest rank reached.</li>
 *   <li><b>asymptotic</b> &mdash; {@code 100 * L / (L + halfPoint)}, used only where the value is
 *       a probability, which genuinely cannot pass one hundred percent.</li>
 *   <li><b>linear then tail</b> &mdash; a straight line to the knee, identical to mcMMO, then a
 *       slow rise forever. There is no level cap and no ceiling.</li>
 * </ul>
 */
public final class Perk {
    public final String id;
    public final String name;
    public final String origin;
    public final String unit;
    public final String overflow;
    public final String notes;
    public final Integer unlockedAt;
    public final List<Rank> ranks;
    public final Double asymptoticHalfPoint;
    public final Double kneeLevel;
    public final Double kneeValue;
    public final double tailPer1000Levels;
    public final Double floor;
    public final Double hardStop;
    public final String hardStopReason;

    /**
     * Any other plain number the perk carries.
     *
     * <p>A few perks need a second figure that the curve does not describe. Critical Strikes
     * is the first: the curve says how often a critical lands and this says how hard. Keeping
     * them here means such a figure still comes from the data rather than being invented in
     * the code, which is the whole point of the skill files.
     */
    public final Map<String, Double> extras;

    /**
     * Any plain piece of text the perk carries, keyed as the data spells it.
     *
     * <p>The same idea as {@link #extras} for words rather than numbers. The Forging perks are
     * what this exists for: each names the enchantment it grants, and that name belongs in the
     * skill file beside the figure, not in a list inside the Java.
     */
    public final Map<String, String> text;

    /**
     * A plain map of one name to another that the perk carries, keyed as the data spells it.
     *
     * <p>Green Thumb and Forester are what this exists for. Nothing about a wheat block says that
     * it grows from wheat seeds, or that an oak log goes back as an oak sapling, so the pairing
     * has to be written down somewhere; this keeps it in the skill file beside the chance of it
     * happening, rather than in a list inside the Java.
     */
    public final Map<String, String> pairs;

    /**
     * Which blocks or entities the perk acts on, as written in the data.
     *
     * <p>Entries beginning with {@code #} are tag names and the rest are plain ids. They are kept
     * as written rather than resolved here, because this class deliberately knows nothing about
     * the game: resolving a tag is the job of the perk that needs it.
     */
    public final List<String> appliesTo;

    /** Ids the perk must never act on, however the applies-to list reads. */
    public final List<String> excludes;

    private Perk(String id, String name, String origin, String unit, String overflow,
                 String notes, Integer unlockedAt, List<Rank> ranks,
                 Double asymptoticHalfPoint, Double kneeLevel, Double kneeValue,
                 double tailPer1000Levels, Double floor, Double hardStop,
                 String hardStopReason, Map<String, Double> extras,
                 Map<String, String> text, Map<String, String> pairs,
                 List<String> appliesTo, List<String> excludes) {
        this.id = id;
        this.name = name;
        this.origin = origin;
        this.unit = unit;
        this.overflow = overflow;
        this.notes = notes;
        this.unlockedAt = unlockedAt;
        this.ranks = ranks;
        this.asymptoticHalfPoint = asymptoticHalfPoint;
        this.kneeLevel = kneeLevel;
        this.kneeValue = kneeValue;
        this.tailPer1000Levels = tailPer1000Levels;
        this.floor = floor;
        this.hardStop = hardStop;
        this.hardStopReason = hardStopReason;
        this.extras = extras;
        this.text = text;
        this.pairs = pairs;
        this.appliesTo = appliesTo;
        this.excludes = excludes;
    }

    static Perk read(JsonObject o) {
        List<Rank> ranks = new ArrayList<>();
        JsonElement rankArray = o.get("ranks");
        if (rankArray != null && rankArray.isJsonArray()) {
            for (JsonElement e : rankArray.getAsJsonArray()) {
                JsonObject r = e.getAsJsonObject();
                ranks.add(new Rank(r.get("level").getAsInt(), r.get("value").getAsDouble(),
                        Json.str(r, "note", "")));
            }
            Collections.sort(ranks);
        }

        // Any number sitting directly on the perk that is not part of its shape. Keys that
        // start with an underscore are notes for a reader and are skipped.
        Map<String, Double> extras = new LinkedHashMap<>();
        Map<String, String> text = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : o.entrySet()) {
            String key = entry.getKey();
            if (Json.isNote(key) || !entry.getValue().isJsonPrimitive()) {
                continue;
            }
            if (entry.getValue().getAsJsonPrimitive().isNumber()) {
                if (!key.equals("unlocked_at")) {
                    extras.put(key, entry.getValue().getAsDouble());
                }
            } else if (entry.getValue().getAsJsonPrimitive().isString()) {
                text.put(key, entry.getValue().getAsString());
            }
        }

        List<String> appliesTo = strings(o, "applies_to");
        List<String> excludes = strings(o, "excludes");

        JsonObject asymptotic = Json.obj(o, "asymptotic");
        JsonObject curve = Json.obj(o, "curve");
        JsonObject stop = Json.obj(o, "hard_stop");
        JsonObject knee = curve == null ? null : Json.obj(curve, "knee");

        return new Perk(
                o.get("id").getAsString(),
                Json.str(o, "name", o.get("id").getAsString()),
                Json.str(o, "origin", "new"),
                Json.str(o, "unit", ""),
                Json.str(o, "overflow", "clamp"),
                Json.str(o, "notes", ""),
                Json.intOrNull(o, "unlocked_at"),
                List.copyOf(ranks),
                asymptotic == null ? null : Json.doubleOrNull(asymptotic, "half_point"),
                knee == null ? null : Json.doubleOrNull(knee, "level"),
                knee == null ? null : Json.doubleOrNull(knee, "value"),
                curve == null ? 0.0 : Json.num(curve, "tail_per_1000_levels", 0.0),
                curve == null ? null : Json.doubleOrNull(curve, "floor"),
                stop == null ? null : Json.doubleOrNull(stop, "value"),
                stop == null ? "" : Json.str(stop, "reason", ""),
                Map.copyOf(extras),
                Map.copyOf(text),
                Map.copyOf(Json.stringMap(o, "pairs")),
                appliesTo,
                excludes
        );
    }

    private static List<String> strings(JsonObject o, String key) {
        JsonElement array = o.get(key);
        if (array == null || !array.isJsonArray()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (JsonElement e : array.getAsJsonArray()) {
            if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
                values.add(e.getAsString());
            }
        }
        return List.copyOf(values);
    }

    /**
     * True when a value past one hundred percent spills into a second helping rather than
     * being thrown away.
     *
     * <p>Double Drops is the case this exists for: at 150% every harvest doubles and half of
     * them treble. A chance that cannot pass certainty, such as a head drop, clamps instead.
     */
    public boolean cascades() {
        return "cascade".equals(overflow);
    }

    /** One of the perk's extra numbers, or the fallback when the data does not carry it. */
    public double extra(String key, double fallback) {
        return extras.getOrDefault(key, fallback);
    }

    /** One of the perk's pieces of text, or the fallback when the data does not carry it. */
    public String textOf(String key, String fallback) {
        return text.getOrDefault(key, fallback);
    }

    /** True when this perk does nothing at all at the given level. */
    public boolean isLocked(double level) {
        return unlockedAt != null && level < unlockedAt;
    }

    /**
     * The perk's value at a level, in whatever {@link #unit} says.
     *
     * @return the value, or {@code Double.NaN} when the perk carries no shape at all, which means
     *         it is a plain switch that is either on or off.
     */
    public double valueAt(double level) {
        if (isLocked(level)) {
            return 0.0;
        }

        double value;
        if (!ranks.isEmpty()) {
            value = 0.0;
            for (Rank r : ranks) {
                if (level >= r.level()) {
                    value = r.value();
                }
            }
        } else if (asymptoticHalfPoint != null) {
            value = 100.0 * level / (level + asymptoticHalfPoint);
        } else if (kneeLevel != null && kneeValue != null) {
            value = level <= kneeLevel
                    ? kneeValue * level / kneeLevel
                    : kneeValue + tailPer1000Levels * (level - kneeLevel) / 1000.0;
            if (floor != null) {
                value = Math.max(value, floor);
            }
        } else {
            return Double.NaN;
        }

        if (hardStop != null) {
            value = Math.min(value, hardStop);
        }
        return value;
    }
}
