package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Optional;

/**
 * Herbalism's Green Thumb and Woodcutting's Forester: putting back what was taken.
 *
 * <p>Two perks, one idea, so one class. A harvested crop plants itself again and a felled tree
 * plants itself again, and in both cases the seed or the sapling comes out of the player's own
 * pack. That is the line this mod keeps everywhere: a perk deletes a chore, it does not make
 * something out of nothing. A farmer with no seeds left still has to go and get some.
 *
 * <p>What counts as fully grown is read from the block's own age property rather than from a list,
 * so wheat at seven, beetroot at three and nether wart at three are all understood without naming
 * any of them. Which crop grows from which seed is named in the data, because nothing about a
 * block says what its seed is.
 */
public final class Replanting {

    private final SkillRegistry registry;

    public Replanting(SkillRegistry registry) {
        this.registry = registry;
    }

    /**
     * A crop has just been harvested: Green Thumb.
     *
     * @return true when something was actually replanted
     */
    public boolean harvested(ServerLevel level, ServerPlayer farmer, BlockPos pos,
                             BlockState state) {
        if (!Perks.earns(farmer)) {
            return false;
        }
        SkillDefinition herbalism = registry.get("herbalism").orElse(null);
        if (herbalism == null) {
            return false;
        }
        Perk perk = herbalism.perk("green_thumb").orElse(null);
        if (perk == null || perk.isLocked(PlayerSkills.level(farmer, herbalism))) {
            return false;
        }
        if (!isFullyGrown(state)) {
            return false;
        }

        double chance = Perks.value(farmer, herbalism, "green_thumb");
        if (Perks.times(chance, false, farmer.getRandom()) <= 0) {
            PerkLog.note(farmer, "Green Thumb " + PerkLog.chance(chance) + " no");
            return false;
        }
        return putBack(level, farmer, pos, state, perk, "Green Thumb");
    }

    /** A tree has just been felled: Forester. */
    public void treeFelled(ServerLevel level, ServerPlayer logger, BlockPos pos,
                           BlockState state) {
        if (!Perks.earns(logger)) {
            return;
        }
        SkillDefinition woodcutting = registry.get("woodcutting").orElse(null);
        if (woodcutting == null) {
            return;
        }
        Perk perk = woodcutting.perk("forester").orElse(null);
        if (perk == null || perk.isLocked(PlayerSkills.level(logger, woodcutting))) {
            return;
        }
        double chance = Perks.value(logger, woodcutting, "forester");
        if (Perks.times(chance, false, logger.getRandom()) <= 0) {
            return;
        }
        putBack(level, logger, pos, state, perk, "Forester");
    }

    /**
     * Takes one of the named items out of the player's pack and puts the young block back.
     *
     * <p>The young block is the block's own default state, which for every crop and every sapling
     * is the first stage of growth. Nothing is placed where it could not survive, so a crop whose
     * farmland was dug out underneath it is simply not replanted.
     */
    private boolean putBack(ServerLevel level, ServerPlayer player, BlockPos pos,
                            BlockState broken, Perk perk, String perkName) {
        String blockId = BuiltInRegistries.BLOCK.getKey(broken.getBlock()).toString();
        String seedId = perk.pairs.get(blockId);
        if (seedId == null) {
            return false;
        }

        Identifier id = Identifier.tryParse(seedId);
        Optional<Item> seed = id == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(id);
        if (seed.isEmpty()) {
            return false;
        }

        BlockState young = youngFormOf(broken, seed.get());
        if (young == null || !young.canSurvive(level, pos) || !level.getBlockState(pos).isAir()) {
            PerkLog.note(player, perkName + ": nowhere to put it back");
            return false;
        }
        if (!takeOne(player, seed.get())) {
            PerkLog.note(player, perkName + ": out of " + seedId);
            return false;
        }

        level.setBlockAndUpdate(pos, young);
        PerkLog.note(player, perkName + " put one back");
        Feedback.replanted(level, pos);
        return true;
    }

    /**
     * What the young version of this block looks like.
     *
     * <p>For a crop it is the broken block's own first stage. For a tree it is whatever block the
     * sapling places, which is not the log that was broken, so the seed item decides instead.
     */
    private BlockState youngFormOf(BlockState broken, Item seed) {
        if (seed instanceof BlockItem planted) {
            return planted.getBlock().defaultBlockState();
        }
        // Nether wart and the two sniffer crops are placed by items that are not block items, so
        // the broken block's own first stage is the right answer for them.
        return broken.getBlock().defaultBlockState();
    }

    /** Whether this block is at the top of its own age range. */
    private boolean isFullyGrown(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (!(property instanceof IntegerProperty age) || !"age".equals(property.getName())) {
                continue;
            }
            int now = state.getValue(age);
            int most = age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
            return now >= most;
        }
        // No age at all, so there is nothing to be grown out of: a lily pad, a flower, bamboo.
        return false;
    }

    /** Removes one of this item from the player's pack. */
    private boolean takeOne(ServerPlayer player, Item wanted) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack held = player.getInventory().getItem(slot);
            if (!held.isEmpty() && held.getItem() == wanted) {
                player.getInventory().removeItem(slot, 1);
                return true;
            }
        }
        return false;
    }

    /** Whether this block is a crop that Green Thumb knows how to put back, grown or not. */
    public boolean isReplantableCrop(BlockState state) {
        SkillDefinition herbalism = registry.get("herbalism").orElse(null);
        if (herbalism == null) {
            return false;
        }
        Perk perk = herbalism.perk("green_thumb").orElse(null);
        if (perk == null) {
            return false;
        }
        return perk.pairs.containsKey(
                BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
    }

    /** Whether this block is one that Row Harvest may take: a crop, and fully grown. */
    public boolean isRipeCrop(BlockState state) {
        return isReplantableCrop(state) && isFullyGrown(state);
    }
}
