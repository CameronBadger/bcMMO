package dev.badger.mcmmo.xp;

import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.perk.Perks;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

/**
 * Pays for a named action, for the skills that earn by doing rather than by breaking or fighting.
 *
 * <p>Breaking a block and landing a hit each had their own class because each has its own event
 * and its own shape of table. Everything else - a brew finished, a fall survived, a catch reeled
 * in, an anvil used - is the same shape: something happened once, the data says what that is
 * worth, and the figure may fade as the skill grows. That is this, and it is deliberately the
 * only place any of it is decided.
 *
 * <p>The action's name is the data's own name for it. Nothing is invented here: a skill that does
 * not name an action pays nothing for it, so a new payout is a line of JSON rather than a line of
 * Java.
 *
 * <p>This is also where an action's payout is rate limited, because rate is a property of the
 * action rather than of the skill. Most actions need no limit: a player cannot brew faster than
 * the stand brews or smelt faster than the furnace smelts, so the game paces them already. A few
 * are paced by how much trouble the player is in instead, and those run away. The data names the
 * limit; this enforces it for every skill at once.
 */
public final class ActionXp {

    /** The length of the budget window: one minute of game time. */
    private static final long WINDOW_TICKS = 1200L;

    private static final int REMEMBER_AT_MOST = 2048;

    /** One player's recent payouts for one action. */
    private record Budget(long windowStartedAt, double paidInWindow, long lastPaidAt) {
    }

    private static final Map<String, Budget> BUDGETS = new HashMap<>();

    private final SkillRegistry registry;

    public ActionXp(SkillRegistry registry) {
        this.registry = registry;
    }

    /** Forget every budget, for when a world closes. */
    public static void clearAll() {
        BUDGETS.clear();
    }

    /**
     * Pays a player for doing something.
     *
     * @param action the action's name, exactly as the skill's data spells it
     * @param times  how many of it: one brew, fourteen points of fall absorbed, nine items smelted
     */
    public void pay(ServerPlayer player, String skillId, String action, double times) {
        if (times <= 0.0 || !Perks.earns(player)) {
            return;
        }
        SkillDefinition skill = registry.get(skillId).orElse(null);
        if (skill == null) {
            return;
        }

        double level = PlayerSkills.level(player, skill);
        double payout = skill.xp.actionValue(action)
                * times
                * skill.xp.fadeMultiplier(action, level);
        if (payout <= 0.0) {
            return;
        }

        double allowed = allowance(player, skill, skillId, action, payout);
        if (allowed > 0.0) {
            PlayerSkills.award(player, skill, allowed);
        }
    }

    /** The skill's own figure for an action, for a caller that has to compare before paying. */
    public double valueOf(String skillId, String action) {
        return registry.get(skillId).map(skill -> skill.xp.actionValue(action)).orElse(0.0);
    }

    /**
     * How much of a payout the data's own limits actually allow, and books what is allowed.
     *
     * <p>Two limits, both optional and both named by the skill file. A cooldown refuses a second
     * payout until enough ticks have passed, which stops the burst. A per-minute ceiling refuses
     * anything past a minute's worth, which stops the grind. An action the data does not limit
     * never touches any of this and is paid in full.
     *
     * <p>The ceiling trims rather than refuses: a payout that would cross the line pays up to the
     * line and no further, so the last point of a part-paid action is not silently thrown away.
     */
    private double allowance(ServerPlayer player, SkillDefinition skill, String skillId,
                             String action, double payout) {
        long cooldown = skill.xp.cooldownTicks(action);
        double cap = skill.xp.maxPerMinute(action);
        if (cooldown <= 0L && cap <= 0.0) {
            return payout;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return payout;
        }

        long now = level.getGameTime();
        String key = player.getUUID() + "/" + skillId + "/" + action;
        Budget budget = BUDGETS.get(key);

        if (budget != null && cooldown > 0L && now - budget.lastPaidAt() < cooldown) {
            return 0.0;
        }

        // A window older than a minute has expired, so the budget starts again from here.
        double paid = 0.0;
        long windowStartedAt = now;
        if (budget != null && now - budget.windowStartedAt() < WINDOW_TICKS) {
            paid = budget.paidInWindow();
            windowStartedAt = budget.windowStartedAt();
        }

        double allowed = payout;
        if (cap > 0.0) {
            allowed = Math.min(payout, Math.max(0.0, cap - paid));
        }
        if (allowed <= 0.0) {
            // Keep the window where it is, so the budget still expires on time.
            BUDGETS.put(key, new Budget(windowStartedAt, paid,
                    budget == null ? now : budget.lastPaidAt()));
            return 0.0;
        }

        if (BUDGETS.size() >= REMEMBER_AT_MOST) {
            BUDGETS.clear();
        }
        BUDGETS.put(key, new Budget(windowStartedAt, paid + allowed, now));
        return allowed;
    }
}
