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
 * A crafted piece has actually been taken.
 *
 * <p>This used to be where the Forging perks were applied, and that was wrong for shift-clicking:
 * by the time this runs, a quick-move has already emptied the result stack into the inventory, so
 * anything written to the stack here is written to a husk. See {@link CraftingMenuMixin}, which is
 * where the marking moved to.
 *
 * <p>What is left here is everything that does not need to edit the item: the cue that says
 * something was forged, and clearing Forging Mastery\'s remembered coin toss so the next craft
 * rolls again. Neither cares that the stack is spent, which is why they can stay.
 *
 * <p>Still the output slot of every crafting grid, the small one in the inventory included, so a
 * take anywhere passes through here exactly once.
 */
@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {

    @Inject(method = "onTake", at = @At("HEAD"))
    private void bcmmo$craftTaken(Player player, ItemStack made, CallbackInfo callback) {
        if (player instanceof ServerPlayer crafter) {
            Injected.craftTaken(crafter, made);
        }
    }
}
