package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Ability;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Herbalism's Green Terra: triple drops while it lasts, and dirt turned back to grass.
 *
 * <p>The drops half is the obvious one. The terraforming half is why the ability was kept at all:
 * on a server with farms, more wheat is worth nothing, but turning a dug-out area back into grass
 * by hand is a chore nothing else in the game removes. Bone meal spreads grass that is already
 * there; it cannot make the first patch.
 *
 * <p>Converting beats the hoe's own tilling while the window is open, on purpose. A player who
 * wanted farmland can get it by closing the window or using a different hoe swing afterwards, and
 * a window is at most twenty-two seconds.
 */
public final class GreenTerra {
    private final SkillRegistry registry;
    private final AbilityEngine engine;

    public GreenTerra(SkillRegistry registry, AbilityEngine engine) {
        this.registry = registry;
        this.engine = engine;
    }

    /** Harvesting while the window is open pays the extra helpings the data asks for. */
    public void onBlockBroken(ServerLevel level, ServerPlayer player, BlockPos pos,
                              BlockState state, BlockEntity blockEntity, boolean wasPlaced) {
        if (wasPlaced || !Perks.earns(player)) {
            return;
        }

        SkillDefinition herbalism = registry.get("herbalism").orElse(null);
        Ability ability = herbalism == null ? null : herbalism.activeAbility().orElse(null);
        if (ability == null) {
            return;
        }

        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (!herbalism.xp.sources.containsKey(blockId)) {
            return;
        }

        if (!engine.isActive(player, "herbalism") && engine.spend(player, "herbalism") <= 0) {
            return;
        }

        // A multiplier of three means the player keeps three lots, so two more are dropped on
        // top of the one the game already gave them.
        int extra = (int) Math.round(ability.number("drop_multiplier", 3)) - 1;
        if (extra <= 0) {
            return;
        }

        List<ItemStack> drops = Block.getDrops(
                state, level, pos, blockEntity, player, player.getMainHandItem());
        for (int helping = 0; helping < extra; helping++) {
            for (ItemStack drop : drops) {
                if (!drop.isEmpty()) {
                    Block.popResource(level, pos, drop.copy());
                }
            }
        }
        Feedback.extraDrop(level, pos);
    }

    /**
     * A hoe used on dirt or a dirt path, while the window is open, turns it into grass.
     *
     * @return a result that consumes the click when it converted something, so the hoe does not
     *         also till it; {@code null} otherwise, which the game reads as no opinion.
     */
    public InteractionResult onUseOnBlock(ItemStack stack, BlockState state, Level rawLevel,
                                          BlockPos pos, Player rawPlayer) {
        if (rawLevel.isClientSide() || !(rawLevel instanceof ServerLevel level)
                || !(rawPlayer instanceof ServerPlayer player)) {
            return null;
        }
        if (!Perks.earns(player)) {
            return null;
        }
        if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_hoe")) {
            return null;
        }

        SkillDefinition herbalism = registry.get("herbalism").orElse(null);
        Ability ability = herbalism == null ? null : herbalism.activeAbility().orElse(null);
        if (ability == null || !ability.convertsDirtToGrass()) {
            return null;
        }

        Block block = state.getBlock();
        boolean convertible = block == Blocks.DIRT || block == Blocks.COARSE_DIRT
                || block == Blocks.DIRT_PATH || block == Blocks.ROOTED_DIRT
                || block == Blocks.PODZOL || block == Blocks.FARMLAND;
        if (!convertible) {
            return null;
        }

        // Grass needs light and air above it to survive. Converting a buried block would have the
        // game turn it straight back, so it is left alone rather than wasting the click.
        if (!level.getBlockState(pos.above()).canBeReplaced()
                && !level.getBlockState(pos.above()).isAir()) {
            return null;
        }

        if (!engine.isActive(player, "herbalism") && engine.spend(player, "herbalism") <= 0) {
            return null;
        }

        level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
        Feedback.extraDrop(level, pos);
        PerkLog.note(player, "Green Terra turned " + BuiltInRegistries.BLOCK.getKey(block).getPath()
                + " into grass");
        return InteractionResult.SUCCESS;
    }
}
