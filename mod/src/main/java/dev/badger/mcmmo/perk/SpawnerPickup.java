package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What Silk Touch II is for: taking a monster spawner out of the ground.
 *
 * <p>Vanilla Silk Touch stops at one level, so a tool at two can only have come from Forging
 * Mastery, and the only thing a server has to decide is what that second level is worth. This is
 * the answer: a spawner, which is otherwise the one block in the game that can never be moved.
 *
 * <p><b>The spawner keeps its own spawn data.</b> That is the whole mechanic and not a detail. A
 * dropped spawner that forgets what it spawned is a pig spawner, and carrying a blaze spawner home
 * only to have it hatch pigs would be worse than not being able to carry it at all. The block
 * entity is saved onto the item exactly as the game saves it to disk, so a skeleton spawner put
 * back down is still a skeleton spawner, with its delay, its ranges and its spawn potentials.
 *
 * <p>The level that unlocks this is named in the Forging Mastery perk rather than written here,
 * because it is exactly the kind of figure a server owner will want to change.
 */
public final class SpawnerPickup {

    private static final String SILK_TOUCH = "minecraft:silk_touch";

    private final SkillRegistry registry;

    public SpawnerPickup(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onBlockBroken(ServerLevel level, ServerPlayer breaker, BlockPos pos,
                              BlockState state, BlockEntity blockEntity) {
        if (!Perks.earns(breaker) || state.getBlock() != Blocks.SPAWNER || blockEntity == null) {
            return;
        }

        int needed = requiredLevel();
        if (needed <= 0) {
            return;
        }
        int held = Enchantments.levelOn(breaker, breaker.getMainHandItem(), SILK_TOUCH);
        if (held < needed) {
            return;
        }

        // Saved exactly as the game saves it to disk, so nothing about the spawner is lost.
        CompoundTag saved = blockEntity.saveCustomOnly(level.registryAccess());
        ItemStack spawner = new ItemStack(Items.SPAWNER);
        spawner.set(DataComponents.BLOCK_ENTITY_DATA,
                TypedEntityData.of(blockEntity.getType(), saved));

        PerkLog.note(breaker, "Silk Touch " + held + " took the spawner, data and all");
        Feedback.spawnerTaken(breaker);
        Block.popResource(level, pos, spawner);
    }

    /** The Silk Touch level a spawner needs, as the data names it. Zero disables this entirely. */
    private int requiredLevel() {
        SkillDefinition smithing = registry.get("smithing").orElse(null);
        if (smithing == null) {
            return 0;
        }
        Perk mastery = smithing.perk("forging_mastery").orElse(null);
        if (mastery == null) {
            return 0;
        }
        return (int) mastery.extra("spawner_silk_touch_level", 0.0);
    }
}
