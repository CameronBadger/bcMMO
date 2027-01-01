package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.Optional;
import java.util.Set;

/**
 * The two things every perk needs: what it is worth to this player, and whether it fires.
 *
 * <p>Nothing here decides a number. The data decides, {@link Perk#valueAt(double)} reads the
 * curve, and this only asks. A perk that behaves differently from the figure {@code /skills}
 * prints would be a bug in one of those two places rather than a disagreement between them.
 */
public final class Perks {
    /**
     * The perks that actually do something, named as skill and perk.
     *
     * <p>Every other perk in the data is a number the game reports and never acts on, and
     * {@code /skills} says so rather than letting a player assume otherwise. Adding a perk
     * means adding it here too, or the command will keep calling it unbuilt.
     */
    public static final Set<String> BUILT = Set.of(
            "swords:lifesteal",
            "swords:momentum",
            "swords:finisher",
            "axes:critical_strikes",
            "axes:disarm",
            "maces:crush",
            "maces:cripple",
            "archery:arrow_retrieval",
            "herbalism:double_drops",
            "woodcutting:rhythm",
            "acrobatics:roll",
            "acrobatics:dodge",
            "acrobatics:trailblazer",
            "mining:vein_miner",
            "swords:sever",
            "maces:ground_pound",
            "archery:recall",
            "herbalism:farmers_diet",
            "acrobatics:silent_step",
            "acrobatics:soft_boots",
            "smithing:template_saver",
            "smithing:mending_efficiency",
            "alchemy:catalysis",
            "alchemy:stable_mixture",
            "axes:greater_impact",
            "mining:stone_fist",
            "mining:prospector",
            "archery:spoils",
            "smithing:forging_unbreaking",
            "smithing:forging_efficiency",
            "smithing:forging_protection",
            "smithing:forging_mastery",
            "smithing:understanding_the_art",
            "herbalism:green_thumb",
            "herbalism:row_harvest",
            "woodcutting:forester",
            "woodcutting:timber_haul",
            "fishing:ice_fishing",
            "fishing:treasure_hunter",
            "excavation:archaeology",
            "alchemy:longer_fuse",
            "smithing:reforge",
            "smithing:disenchant",
            "mining:tailings",
            "mining:blast_mining",
            "fishing:shake",
            "fishing:magic_hunter");

    public static boolean isBuilt(String skillId, String perkId) {
        return BUILT.contains(skillId + ":" + perkId);
    }

    /** The active abilities that do something, keyed the same way as the perks. */
    private static final Set<String> BUILT_ABILITIES = Set.of(
            "mining:super_breaker",
            "excavation:giga_drill_breaker",
            "woodcutting:tree_feller",
            "herbalism:green_terra",
            "swords:serrated_strikes",
            "axes:skull_splitter");

    public static boolean isBuiltAbility(String skillId, String abilityId) {
        return BUILT_ABILITIES.contains(skillId + ":" + abilityId);
    }

    private Perks() {
    }

    /** The perk, if this skill has it at all. */
    public static Optional<Perk> of(SkillDefinition skill, String perkId) {
        return skill.perk(perkId);
    }

    /**
     * What the perk is worth to this player right now, in whatever unit the perk names.
     *
     * <p>Zero when the perk is missing, still locked, or is a plain on-or-off switch with no
     * number behind it, so a caller can treat zero as "does not apply" without a special case.
     */
    public static double value(ServerPlayer player, SkillDefinition skill, String perkId) {
        return skill.perk(perkId)
                .map(perk -> perk.valueAt(PlayerSkills.level(player, skill)))
                .filter(value -> !Double.isNaN(value))
                .orElse(0.0);
    }

    /**
     * How many times a percentage chance fires.
     *
     * <p>Below one hundred percent this is one or none. Above it, a clamping perk still gives at
     * most one, because its number is a probability and a probability cannot pass certainty; a
     * cascading perk gives one helping per whole hundred and rolls for the remainder, so 150%
     * always doubles and doubles again half the time.
     */
    public static int times(double percent, boolean cascade, RandomSource random) {
        if (percent <= 0.0) {
            return 0;
        }
        if (!cascade) {
            return random.nextDouble() * 100.0 < Math.min(percent, 100.0) ? 1 : 0;
        }
        int guaranteed = (int) (percent / 100.0);
        double remainder = percent - guaranteed * 100.0;
        return guaranteed + (random.nextDouble() * 100.0 < remainder ? 1 : 0);
    }

    /** True when a player is actually playing, rather than watching or building. */
    public static boolean earns(ServerPlayer player) {
        return !player.isSpectator() && !player.isCreative();
    }
}
