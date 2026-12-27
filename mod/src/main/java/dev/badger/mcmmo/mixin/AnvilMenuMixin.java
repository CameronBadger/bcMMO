package dev.badger.mcmmo.mixin;

import dev.badger.mcmmo.xp.Earned;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Smithing experience from an anvil.
 *
 * <p>Read before the anvil consumes anything, because what was put in is what says whether this
 * was a repair, a combination of two enchanted items, or a book being applied - and the amount
 * mended can only be worked out by comparing the item that went in with the one coming out.
 *
 * <p>The two input slots are reached through {@link ItemCombinerMenuAccessor}, since the anvil
 * inherits them from the same base the smithing table does.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    @Inject(method = "onTake", at = @At("HEAD"))
    private void mcmmo$anvilWork(Player player, ItemStack result, CallbackInfo callback) {
        if (!(player instanceof ServerPlayer smith)) {
            return;
        }
        Container inputs = ((ItemCombinerMenuAccessor) (Object) this).mcmmo$inputSlots();
        Earned.anvilled(smith, inputs.getItem(0), inputs.getItem(1), result);
    }
}
