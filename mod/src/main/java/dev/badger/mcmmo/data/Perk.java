package dev.badger.mcmmo.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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

    private Perk(String id, String name, String origin, String unit, String overflow,
                 String notes, Integer unlockedAt, List<Rank> ranks,
                 Double asymptoticHalfPoint, Double kneeLevel, Double kneeValue,
                 double tailPer1000Levels, Double floor, Double hardStop,
                 String hardStopReason) {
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
                stop == null ? "" : Json.str(stop, "reason", "")
        );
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
