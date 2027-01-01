package dev.badger.bcmmo.xp;

import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.player.PlayerSkills;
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
 *
 * <p>Whether the player placed the block is passed in rather than looked up here. The perks ask
 * the same question about the same break, and the record of a placement is spent when it is
 * read, so one caller has to read it and hand the answer to everybody.
 */
public final class BlockBreakXp {
    private final SkillRegistry registry;

    public BlockBreakXp(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onBlockBroken(Level level, Player player, BlockPos pos, BlockState state,
                              boolean wasPlaced) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (serverPlayer.isSpectator() || serverPlayer.isCreative()) {
            return;
        }

        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();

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
