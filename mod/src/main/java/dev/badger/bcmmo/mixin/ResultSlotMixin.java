package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.perk.Injected;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The three Forging perks, applied the moment a piece leaves the crafting grid.
 *
 * <p>This is the output slot of every crafting grid, the small one in the inventory included, so
 * anything a player crafts anywhere passes through here exactly once. The furnace and the anvil
 * have output slots of their own and are untouched by this, which is correct: those are not
 * crafting, and the perks exist to reward crafting in particular.
 *
 * <p>Injected at the head, where the stack handed in is the very stack the player is now holding,
 * so changing its enchantments changes the piece they walked away with. Nothing is cancelled and
 * nothing is replaced; one component on one stack is edited in place.
 */
@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {

    @Inject(method = "onTake", at = @At("HEAD"))
    private void bcmmo$crafted(Player player, ItemStack made, CallbackInfo callback) {
        if (player instanceof ServerPlayer crafter) {
            Injected.crafted(crafter, made);
        }
    }
}
