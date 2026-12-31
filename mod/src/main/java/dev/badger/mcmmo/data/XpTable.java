package dev.badger.mcmmo.data;

import com.google.gson.JsonObject;

import java.util.Map;

/**
 * How a skill earns experience, and how experience becomes a level.
 *
 * <p>Cost per level is {@code base * level^growth}. Growth is kept at zero across the whole set,
 * which makes a level a direct measure of hours played: level 1000 arrives after
 * {@code intendedHoursToKnee} hours of focused play, and the hours axis means total time in the
 * world rather than time spent on this one skill.
 */
public final class XpTable {
    public final double base;
    public final double growth;
    public final double estimatedXpPerHour;
    public final int intendedHoursToKnee;
    public final String hoursMean;
    public final String rateBasis;
    public final String rateNote;

    /** Experience for breaking a block, keyed by block id. Empty for a combat skill. */
    public final Map<String, Double> sources;

    /**
     * Experience for a named action, keyed by the action's name in the data.
     *
     * <p>This is how every skill that is neither block-breaking nor combat is paid: brewing a
     * potion, landing a fall, reeling in a catch, working at an anvil. The names are the data's
     * own, and the code that fires an action quotes the same name, so a payout can be retuned
     * without touching a line of Java.
     */
    public final Map<String, Double> actionValues;

    /**
     * Which action a particular thing counts as, keyed by the thing and holding the action's name.
     *
     * <p>Some actions cannot be told apart from the event alone. A fishing catch is the clear
     * case: the game sorts its loot into fish, treasure and junk inside a table and hands a mod
     * only the item, so the data says which items are which. Anything the table does not name
     * falls back to whatever the code that reads it treats as ordinary.
     */
    public final Map<String, String> actionCategories;

    /** Experience per point of damage dealt. Zero for a gathering skill. */
    public final double perDamagePoint;

    /** Multiplier on combat experience, keyed by the target's entity id. */
    public final Map<String, Double> targetMultipliers;

    /**
     * Sources whose payout fades as the skill grows, keyed by source name, holding the level at
     * which the source is worth half. See {@link #fadeMultiplier(String, double)}.
     */
    public final Map<String, Double> fadingHalfLevel;

    /**
     * Conditions that pay nothing at all, whatever the level, keyed by condition name and holding
     * the reason. These are anti-exploit rules rather than balance curves, so they never soften.
     */
    public final Map<String, String> deniedSources;

    /** When true, a block the player placed earns nothing. */
    public final boolean naturalBlocksOnly;

    /**
     * How long an action must wait between payouts, keyed by action name and holding ticks.
     *
     * <p>A guard against frequency rather than against value. Some actions can happen many times
     * a second through no skill at all: a player pinned by three mobs dodges as fast as they are
     * hit. Cutting what such an action is worth would punish the ordinary case too, so the data
     * caps how often it pays instead of how much.
     */
    public final Map<String, Double> payoutCooldownTicks;

    /**
     * The most an action may pay in any one minute, keyed by action name.
     *
     * <p>The ceiling that makes a mob pit pointless. A cooldown alone only slows a farm down; a
     * budget stops it, because standing in the same danger for an hour buys no more than the
     * minute's worth the data allows.
     */
    public final Map<String, Double> payoutMaxPerMinute;

    private XpTable(double base, double growth, double estimatedXpPerHour, int intendedHoursToKnee,
                    String hoursMean, String rateBasis, String rateNote,
                    Map<String, Double> sources, Map<String, Double> actionValues,
                    Map<String, String> actionCategories, double perDamagePoint,
                    Map<String, Double> targetMultipliers, Map<String, Double> fadingHalfLevel,
                    Map<String, String> deniedSources, boolean naturalBlocksOnly,
                    Map<String, Double> payoutCooldownTicks,
                    Map<String, Double> payoutMaxPerMinute) {
        this.base = base;
        this.growth = growth;
        this.estimatedXpPerHour = estimatedXpPerHour;
        this.intendedHoursToKnee = intendedHoursToKnee;
        this.hoursMean = hoursMean;
        this.rateBasis = rateBasis;
        this.rateNote = rateNote;
        this.sources = sources;
        this.actionValues = actionValues;
        this.actionCategories = actionCategories;
        this.perDamagePoint = perDamagePoint;
        this.targetMultipliers = targetMultipliers;
        this.fadingHalfLevel = fadingHalfLevel;
        this.deniedSources = deniedSources;
        this.naturalBlocksOnly = naturalBlocksOnly;
        this.payoutCooldownTicks = payoutCooldownTicks;
        this.payoutMaxPerMinute = payoutMaxPerMinute;
    }

    static XpTable read(JsonObject o) {
        return new XpTable(
                Json.num(o, "base", 1000.0),
                Json.num(o, "growth", 0.0),
                Json.num(o, "estimated_xp_per_hour", 0.0),
                (int) Json.num(o, "intended_hours_to_knee", 400),
                Json.str(o, "hours_mean", "total play"),
                Json.str(o, "rate_basis", "assumed"),
                Json.str(o, "rate_note", ""),
                Map.copyOf(Json.numberMap(o, "sources")),
                Map.copyOf(Json.numberMap(o, "action_values")),
                Map.copyOf(Json.stringMap(o, "action_categories")),
                Json.num(o, "per_damage_point", 0.0),
                Map.copyOf(Json.numberMap(o, "target_multipliers")),
                Map.copyOf(Json.nestedNumberMap(o, "fading_sources", "half_value_at_level")),
                Map.copyOf(Json.stringMap(o, "denied_sources")),
                Json.bool(o, "natural_blocks_only", false),
                Map.copyOf(Json.nestedNumberMap(o, "payout_limits", "cooldown_ticks")),
                Map.copyOf(Json.nestedNumberMap(o, "payout_limits", "max_per_minute"))
        );
    }

    /**
     * What a named action is worth, or zero when the data does not name it.
     *
     * <p>Zero rather than an error, so a skill that has not been given a figure for an action
     * simply does not pay for it, and adding the figure later is a data change on its own.
     */
    public double actionValue(String action) {
        return actionValues.getOrDefault(action, 0.0);
    }

    /** Total experience needed to reach a level from nothing. */
    public double totalXpForLevel(int level) {
        if (level <= 0) {
            return 0.0;
        }
        if (growth == 0.0) {
            return base * level;
        }
        double total = 0.0;
        for (int l = 1; l <= level; l++) {
            total += base * Math.pow(l, growth);
        }
        return total;
    }

    /** The level a total experience figure buys. There is no maximum. */
    public int levelFor(double totalXp) {
        if (totalXp < base) {
            return 0;
        }
        if (growth == 0.0) {
            return (int) Math.floor(totalXp / base);
        }
        int level = 0;
        double spent = 0.0;
        while (true) {
            double next = base * Math.pow(level + 1, growth);
            if (spent + next > totalXp) {
                return level;
            }
            spent += next;
            level++;
        }
    }

    /** Experience still owed before the next level. */
    public double xpIntoLevel(double totalXp) {
        return totalXp - totalXpForLevel(levelFor(totalXp));
    }

    /** Experience the next level costs on its own. */
    public double xpForNextLevel(double totalXp) {
        int level = levelFor(totalXp);
        return totalXpForLevel(level + 1) - totalXpForLevel(level);
    }

    /**
     * How much of a fading source still counts at this level.
     *
     * <p>The curve is {@code 1 / (1 + level / halfLevel)}, so the source is worth exactly half at
     * the level named in the data, a third at twice that level, and never quite nothing. Sources
     * that are not listed never fade.
     */
    /** True when this condition pays nothing at all, whatever the level. */
    public boolean isDenied(String condition) {
        return deniedSources.containsKey(condition);
    }

    /** Why a condition is refused, for the command that explains a skill. */
    public String denialReason(String condition) {
        return deniedSources.getOrDefault(condition, "");
    }

    public double fadeMultiplier(String source, double level) {
        Double halfLevel = fadingHalfLevel.get(source);
        if (halfLevel == null || halfLevel <= 0.0) {
            return 1.0;
        }
        return 1.0 / (1.0 + level / halfLevel);
    }

    /** Ticks this action must wait between payouts, or zero when the data sets no limit. */
    public long cooldownTicks(String action) {
        Double ticks = payoutCooldownTicks.get(action);
        return ticks == null ? 0L : (long) Math.max(0.0, ticks);
    }

    /** The most this action may pay in a minute, or zero when the data sets no ceiling. */
    public double maxPerMinute(String action) {
        Double cap = payoutMaxPerMinute.get(action);
        return cap == null ? 0.0 : Math.max(0.0, cap);
    }
}
