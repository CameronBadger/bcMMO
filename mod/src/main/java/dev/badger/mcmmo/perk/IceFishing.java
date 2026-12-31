package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fishing's Ice Fishing: the bobber melts a hole where it lands.
 *
 * <p>Copied from mcMMO unchanged, because the problem it solves has not changed: a frozen lake
 * cannot be fished, and digging a hole with a shovel every time is a chore with no decision in it.
 *
 * <p>It melts to water rather than to air, so the hole is fishable the instant it appears and the
 * bobber does not simply fall through. In a cold biome it also freezes over again on its own,
 * which means the perk has to work every cast rather than once, and that is why it is checked on
 * the bobber's own tick instead of on the throw.
 */
public final class IceFishing {

    private final SkillRegistry registry;

    public IceFishing(SkillRegistry registry) {
        this.registry = registry;
    }

    /**
     * Called every tick the bobber is in the world.
     *
     * <p>Deliberately cheap when nothing is happening: it looks at the one block the bobber is in,
     * and everything else only runs when that block turns out to be ice.
     */
    public void onHookTick(ServerPlayer angler, ServerLevel level, BlockPos at) {
        BlockState here = level.getBlockState(at);
        if (!isIce(here)) {
            return;
        }
        if (!Perks.earns(angler)) {
            return;
        }

        SkillDefinition fishing = registry.get("fishing").orElse(null);
        if (fishing == null) {
            return;
        }
        Perk perk = fishing.perk("ice_fishing").orElse(null);
        if (perk == null || perk.isLocked(PlayerSkills.level(angler, fishing))) {
            return;
        }
        if (!BlockMatch.matches(perk, here)) {
            return;
        }
        int reach = (int) Perks.value(angler, fishing, "ice_fishing");
        if (reach < 0) {
            return;
        }

        int melted = 0;
        BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                spot.set(at.getX() + dx, at.getY(), at.getZ() + dz);
                if (isIce(level.getBlockState(spot))) {
                    level.setBlockAndUpdate(spot, Blocks.WATER.defaultBlockState());
                    melted++;
                }
            }
        }

        if (melted > 0) {
            PerkLog.note(angler, "Ice Fishing melted " + melted + " block(s)");
            Feedback.iceMelted(angler);
        }
    }

    private boolean isIce(BlockState state) {
        return state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE)
                || state.is(Blocks.BLUE_ICE) || state.is(Blocks.FROSTED_ICE);
    }
}
