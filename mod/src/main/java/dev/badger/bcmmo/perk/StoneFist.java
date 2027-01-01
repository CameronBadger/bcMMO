package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.player.PlayerSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Mining's Stone Fist: a stone-tier block broken bare-handed still drops.
 *
 * <p>Nothing here makes anything faster. Bare hands are as slow as they have always been, and that
 * is deliberate: the perk exists so that shaping a build does not mean a tool swap and a tool's
 * durability, not so that stone comes out quicker. Anyone in a hurry still reaches for a pickaxe.
 *
 * <p>The drops are worked out as though a stone pickaxe had been used, which is the whole claim
 * the perk makes. No Fortune and no Silk Touch, because the player is holding neither; a fist
 * cannot carry an enchantment.
 *
 * <p>Blocks needing iron or better are excluded in the data, so this is never a way past a tool
 * requirement. Diamond still needs a real pickaxe.
 */
public final class StoneFist {
    private final SkillRegistry registry;

    public StoneFist(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onBlockBroken(ServerLevel level, ServerPlayer player, BlockPos pos,
                              BlockState state, BlockEntity blockEntity) {
        if (!Perks.earns(player) || !player.getMainHandItem().isEmpty()) {
            return;
        }
        // A block that drops for bare hands anyway needs no help, and helping it would double it.
        if (!state.requiresCorrectToolForDrops()) {
            return;
        }

        SkillDefinition mining = registry.get("mining").orElse(null);
        if (mining == null) {
            return;
        }
        Perk perk = mining.perk("stone_fist").orElse(null);
        if (perk == null || perk.isLocked(PlayerSkills.level(player, mining))) {
            return;
        }
        if (!BlockMatch.matches(perk, state)) {
            return;
        }

        // What a stone pickaxe would have produced, which is exactly what the perk promises.
        ItemStack asThoughPicked = new ItemStack(Items.STONE_PICKAXE);
        List<ItemStack> drops = Block.getDrops(
                state, level, pos, blockEntity, player, asThoughPicked);
        if (drops.isEmpty()) {
            return;
        }

        PerkLog.note(player, "Stone Fist dropped " + drops.size() + " bare-handed");
        Feedback.shaped(player);
        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
                Block.popResource(level, pos, drop.copy());
            }
        }
    }
}
