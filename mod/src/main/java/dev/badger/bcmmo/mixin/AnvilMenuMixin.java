package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.xp.Earned;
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
 *
 * <p>This used to do a second job. Smithing had two anvil perks of its own, Reforge and Disenchant,
 * which the vanilla anvil has no idea about, so the mod wrote a result into the slot the anvil had
 * given up on - from an injection at every one of the five exits of the anvil\'s result method,
 * running on every slot change and every letter typed. Both perks have since been cut, Disenchant
 * on 1 January 2027 and Reforge later the same day, so that injection is gone with them. What is
 * left is a single read when the result is taken, which is the cheapest thing this file has ever
 * been and no longer sits in the path of everyone\'s anvil.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    @Inject(method = "onTake", at = @At("HEAD"))
    private void bcmmo$anvilWork(Player player, ItemStack result, CallbackInfo callback) {
        if (!(player instanceof ServerPlayer smith)) {
            return;
        }
        Container inputs = ((ItemCombinerMenuAccessor) (Object) this).bcmmo$inputSlots();
        Earned.anvilled(smith, inputs.getItem(0), inputs.getItem(1), result);
    }
}
