package dev.badger.mcmmo.player;

import com.mojang.serialization.Codec;

import java.util.HashMap;
import java.util.Map;

/**
 * One player's experience in every skill, keyed by skill id.
 *
 * <p>Experience is kept as a total, never as a level. The level is always derived, so retuning
 * {@code base} in the data changes everyone's level without rewriting a single save.
 */
public final class SkillState {
    public static final Codec<SkillState> CODEC = Codec
            .unboundedMap(Codec.STRING, Codec.DOUBLE)
            .xmap(stored -> new SkillState(new HashMap<>(stored)), state -> state.totals);

    private final Map<String, Double> totals;

    private SkillState(Map<String, Double> totals) {
        this.totals = totals;
    }

    public static SkillState empty() {
        return new SkillState(new HashMap<>());
    }

    public double total(String skillId) {
        return totals.getOrDefault(skillId, 0.0);
    }

    /** Adds experience and returns the new total. Never goes below zero. */
    public double add(String skillId, double amount) {
        double updated = Math.max(0.0, total(skillId) + amount);
        totals.put(skillId, updated);
        return updated;
    }

    public void set(String skillId, double amount) {
        totals.put(skillId, Math.max(0.0, amount));
    }

    public Map<String, Double> snapshot() {
        return Map.copyOf(totals);
    }

    /** A copy, so that a player's state is never shared between two players. */
    public SkillState copy() {
        return new SkillState(new HashMap<>(totals));
    }
}
