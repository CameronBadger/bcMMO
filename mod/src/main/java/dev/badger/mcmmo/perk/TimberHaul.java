package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/**
 * Woodcutting's Timber Haul: what a felled tree dropped goes into the pack.
 *
 * <p>A big tree comes down as thirty or forty separate item entities scattered over a dozen
 * blocks, every one of which has to be walked over. On a server with tree farms that is both the
 * chore and a real cost in entities, and this removes both without changing a single drop.
 *
 * <p>It runs immediately after the sweep rather than a tick later, which matters: the drops have
 * only just been created, so nothing else near the stump is young enough to be caught up in it.
 */
public final class TimberHaul {

    /** How far around the stump to sweep. A tall tree's drops land within this. */
    private static final double REACH = 10.0;

    /** How old a drop may be and still count as part of this tree, in ticks. */
    private static final int FRESH_WITHIN_TICKS = 2;

    private final SkillRegistry registry;

    public TimberHaul(SkillRegistry registry) {
        this.registry = registry;
    }

    /** Called straight after Tree Feller has taken a tree. */
    public void treeFelled(ServerLevel level, ServerPlayer logger, BlockPos stump) {
        if (!Perks.earns(logger)) {
            return;
        }
        SkillDefinition woodcutting = registry.get("woodcutting").orElse(null);
        if (woodcutting == null) {
            return;
        }
        Perk perk = woodcutting.perk("timber_haul").orElse(null);
        if (perk == null || perk.isLocked(PlayerSkills.level(logger, woodcutting))) {
            return;
        }

        AABB around = new AABB(stump).inflate(REACH);
        int taken = Haul.collect(level, logger, around, FRESH_WITHIN_TICKS);
        if (taken > 0) {
            PerkLog.note(logger, "Timber Haul took " + taken + " stack(s) to the pack");
            Feedback.hauled(logger, taken);
        }
    }
}
