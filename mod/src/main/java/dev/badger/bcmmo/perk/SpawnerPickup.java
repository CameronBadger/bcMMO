package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.SpawnData;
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
        String mob = spawnsWhat(saved);
        label(spawner, mob);

        PerkLog.note(breaker, "Silk Touch " + held + " took the "
                + (mob.isEmpty() ? "spawner" : mob + " spawner") + ", data and all");
        Feedback.spawnerTaken(breaker);
        Block.popResource(level, pos, spawner);
    }

    /**
     * What the saved spawner spawns, as a plain name, or empty when it does not say.
     *
     * <p>Read from the tag the game itself just wrote rather than from the live block entity, so
     * what the label claims and what the item carries cannot disagree. Both key names come from the
     * game's own constants: a spawner's data holds a {@code SpawnData} compound, which holds an
     * {@code entity} compound, whose {@code id} is the entity type.
     */
    private static String spawnsWhat(CompoundTag saved) {
        String id = saved
                .getCompoundOrEmpty(BaseSpawner.SPAWN_DATA_TAG)
                .getCompoundOrEmpty(SpawnData.ENTITY_TAG)
                .getStringOr("id", "");
        return id.isEmpty() ? "" : Forged.readable(id);
    }

    /**
     * Says on the item what the spawner is for.
     *
     * <p>A spawner item carrying spawn data looks exactly like an empty one: the game shows nothing
     * about its contents, so a player holding two of them cannot tell a blaze spawner from a
     * skeleton one, and cannot tell either from a spawner that really is empty. That is worth
     * fixing on its own, and it also makes the mechanic checkable — if the label says Blaze, the
     * data is there.
     *
     * <p>The name and the lore are both plain item data, which a vanilla client renders without
     * being asked. Nothing here depends on the client running this mod.
     */
    private static void label(ItemStack spawner, String mob) {
        if (mob.isEmpty()) {
            return;
        }
        spawner.set(DataComponents.CUSTOM_NAME,
                Component.literal(mob + " Spawner").withStyle(ChatFormatting.AQUA));
        spawner.set(DataComponents.LORE, new ItemLore(java.util.List.of(
                Component.literal("Spawns " + mob).withStyle(ChatFormatting.GRAY))));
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
