package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.McmmoFabric;
import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.server.level.ServerPlayer;

/**
 * One safe way to ask "what is this perk worth to this player", for code that runs inside the
 * game's own methods.
 *
 * <p>Every perk built on a Fabric event can reach the registry through the object it was handed
 * at start-up. A mixin cannot: it runs inside a vanilla class that knows nothing about this mod,
 * and it can run before the mod has finished loading, or in a world that is shutting down. So
 * every lookup here answers zero rather than throwing, and a mixin that reads zero does nothing,
 * which leaves the game exactly as it found it.
 *
 * <p>Zero is also the honest answer for a locked perk, a missing skill file and a player in
 * creative or spectator, so one number covers every reason a perk should stay out of the way.
 */
public final class PerkValues {
    private PerkValues() {
    }

    /**
     * The perk's value for this player, in whatever unit the skill file names it, or zero.
     *
     * <p>A perk with no shape at all, which the data writes as a plain on-or-off switch, reads as
     * {@link Double#NaN} from the curve. That is reported here as zero as well: a mixin needs a
     * number to compare, and no built perk is a bare switch.
     */
    public static double of(ServerPlayer player, String skillId, String perkId) {
        if (player == null || !Perks.earns(player)) {
            return 0.0;
        }
        SkillDefinition skill = skill(skillId);
        if (skill == null) {
            return 0.0;
        }
        Perk perk = skill.perk(perkId).orElse(null);
        if (perk == null) {
            return 0.0;
        }
        double value = perk.valueAt(PlayerSkills.level(player, skill));
        return Double.isNaN(value) ? 0.0 : value;
    }

    /** True once in every hundred rolls for each percentage point the perk is worth. */
    public static boolean rolls(ServerPlayer player, String skillId, String perkId) {
        double percent = of(player, skillId, perkId);
        return percent > 0.0 && player.getRandom().nextDouble() * 100.0 < percent;
    }

    /** The skill, or null when the registry is not up yet. Never throws. */
    private static SkillDefinition skill(String skillId) {
        try {
            return McmmoFabric.registry().get(skillId).orElse(null);
        } catch (IllegalStateException notLoadedYet) {
            return null;
        }
    }
}
