package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Herbalism: a harvest sometimes yields twice, and past certainty sometimes three times.
 *
 * <p>The extra drops are worked out from the block's own loot table with the player's own tool,
 * so Fortune, Silk Touch and every other enchantment are already accounted for. Nothing about the
 * first helping is altered; a second copy is simply dropped beside it.
 *
 * <p><b>A block the player placed is refused, even though it still pays experience.</b> Almost
 * every herbalism block can be placed from the inventory - a flower, a lily pad, bamboo, a
 * pumpkin - so without that rule, placing one and breaking it again would hand back two, which is
 * making items out of nothing. Experience can afford to be generous here because experience is not
 * an item; a drop cannot.
 *
 * <p>The cost of that rule is a replanted crop, which the mod cannot tell apart from a placed
 * block, so a farm harvested in the same session it was sown loses the perk. That is a known
 * trade and it is recorded in the design document rather than hidden here.
 */
public final class DoubleDrops {
    private final SkillRegistry registry;

    public DoubleDrops(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onBlockBroken(ServerLevel level, ServerPlayer player, BlockPos pos,
                              BlockState state, BlockEntity blockEntity, boolean wasPlaced) {
        if (wasPlaced || !Perks.earns(player)) {
            return;
        }

        SkillDefinition herbalism = registry.get("herbalism").orElse(null);
        if (herbalism == null) {
            return;
        }

        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (!herbalism.xp.sources.containsKey(blockId)) {
            return;
        }

        Perk perk = herbalism.perk("double_drops").orElse(null);
        if (perk == null) {
            return;
        }

        double percent = perk.valueAt(PlayerSkills.level(player, herbalism));
        int extraHelpings = Perks.times(percent, perk.cascades(), player.getRandom());
        if (extraHelpings <= 0) {
            return;
        }

        Feedback.extraDrop(level, pos);

        List<ItemStack> drops = Block.getDrops(
                state, level, pos, blockEntity, player, player.getMainHandItem());
        for (int helping = 0; helping < extraHelpings; helping++) {
            for (ItemStack drop : drops) {
                if (!drop.isEmpty()) {
                    Block.popResource(level, pos, drop.copy());
                }
            }
        }
    }
}
