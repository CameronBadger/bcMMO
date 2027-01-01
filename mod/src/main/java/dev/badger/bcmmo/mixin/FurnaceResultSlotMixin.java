package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.perk.Injected;
import dev.badger.bcmmo.xp.Earned;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Smithing experience from smelting, paid when the result is taken out.
 *
 * <p>Taken out rather than produced, on purpose: a furnace that smelts into a hopper while nobody
 * is there belongs to the hopper, not to a player, and there would be no one to pay. Paying on
 * collection also means a stack pays once for every item in it.
 *
 * <p>This is the smallest payout in the skill and the only one that fades away entirely, so a
 * furnace array is a way to start the skill and never a way to finish it.
 */
@Mixin(FurnaceResultSlot.class)
public abstract class FurnaceResultSlotMixin {

    @Inject(method = "onTake", at = @At("HEAD"))
    private void bcmmo$smelted(Player player, ItemStack taken, CallbackInfo callback) {
        if (player instanceof ServerPlayer smith) {
            Earned.smelted(smith, taken.getCount());
            Injected.smelted(smith, taken.getCount());
        }
    }
}
