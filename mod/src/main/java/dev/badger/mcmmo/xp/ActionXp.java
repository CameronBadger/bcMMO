package dev.badger.mcmmo.xp;

import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.perk.Perks;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.server.level.ServerPlayer;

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
 */
public final class ActionXp {
    private final SkillRegistry registry;

    public ActionXp(SkillRegistry registry) {
        this.registry = registry;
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
        if (payout > 0.0) {
            PlayerSkills.award(player, skill, payout);
        }
    }

    /** The skill's own figure for an action, for a caller that has to compare before paying. */
    public double valueOf(String skillId, String action) {
        return registry.get(skillId).map(skill -> skill.xp.actionValue(action)).orElse(0.0);
    }
}
