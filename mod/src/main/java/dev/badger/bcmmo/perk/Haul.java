package dev.badger.bcmmo.perk;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;

/**
 * Sweeping freshly dropped items into a player's pack.
 *
 * <p>Shared by Timber Haul and Spoils, which want the same thing for different reasons: one is
 * tired of chasing logs around a stump and the other is tired of walking to where an arrow landed.
 *
 * <p>Two rules make this safe. Only items younger than a few ticks are taken, so a pile that was
 * already lying there stays where it is rather than leaping into somebody's pack; and anything
 * that will not fit is left on the ground, because a full inventory is not a reason to delete a
 * drop.
 */
public final class Haul {
    private Haul() {
    }

    /**
     * Moves every fresh dropped item inside the box into the player's pack.
     *
     * @param maxAgeTicks how old a drop may be and still count as part of what just happened
     * @return how many stacks were taken, whole or in part
     */
    public static int collect(ServerLevel level, ServerPlayer player, AABB box, int maxAgeTicks) {
        int taken = 0;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (item.isRemoved() || item.tickCount > maxAgeTicks) {
                continue;
            }
            if (!player.getInventory().add(item.getItem())) {
                continue;
            }
            if (item.getItem().isEmpty()) {
                item.discard();
            }
            taken++;
        }
        return taken;
    }
}
