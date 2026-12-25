package dev.badger.mcmmo.xp;

import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Turns a broken block into experience for whichever skill claims it.
 *
 * <p>A block appears in at most one skill's source table, so there is no sharing rule to argue
 * about. The payout is the table value, reduced by the fading curve for that block, and refused
 * outright when the player put the block there and the skill asks for natural blocks only.
 */
public final class BlockBreakXp {
    private final SkillRegistry registry;

    public BlockBreakXp(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onBlockBroken(Level level, Player player, BlockPos pos, BlockState state) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (serverPlayer.isSpectator() || serverPlayer.isCreative()) {
            return;
        }

        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        boolean wasPlaced = PlacedBlocks.consume(level, pos);

        for (SkillDefinition skill : registry.skillsForBlock(blockId)) {
            if (skill.xp.naturalBlocksOnly && wasPlaced) {
                continue;
            }

            double level0 = PlayerSkills.level(serverPlayer, skill);
            double payout = skill.xp.sources.getOrDefault(blockId, 0.0)
                    * skill.xp.fadeMultiplier(blockId, level0);
            if (payout > 0.0) {
                PlayerSkills.award(serverPlayer, skill, payout);
            }
        }
    }
}
