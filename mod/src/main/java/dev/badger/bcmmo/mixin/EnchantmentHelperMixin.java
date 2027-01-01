package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.perk.ForgingBonus;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

/**
 * Where a forging mark is redeemed: both of the ways an enchantment can land on an item.
 *
 * <p>There are two, and they do not share a path, which is the whole reason this mixin names two
 * methods instead of one.
 *
 * <ul>
 *   <li><b>The enchanting table</b> goes through {@code ItemStack.enchant}, which is itself a call
 *       to {@code updateEnchantments}.</li>
 *   <li><b>The anvil</b> does not. It builds the finished enchantment list itself and hands it
 *       straight to {@code setEnchantments}, so a hook on the other method would never see a book
 *       being applied — the commoner case of the two for anything past level one.</li>
 * </ul>
 *
 * <p>Both fire after the game has finished writing, so the level being raised is the real one the
 * player ended up with rather than a guess at what they were about to get. Neither cancels
 * anything; a fault in the mod's own bookkeeping must never stop an enchantment working.
 */
@Mixin(EnchantmentHelper.class)
public class EnchantmentHelperMixin {

    @Inject(
            method = "setEnchantments(Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/item/enchantment/ItemEnchantments;)V",
            at = @At("RETURN"))
    private static void bcmmo$redeemAfterSet(ItemStack stack, ItemEnchantments enchantments,
                                             CallbackInfo callback) {
        ForgingBonus.redeem(stack);
    }

    @Inject(
            method = "updateEnchantments(Lnet/minecraft/world/item/ItemStack;"
                    + "Ljava/util/function/Consumer;)"
                    + "Lnet/minecraft/world/item/enchantment/ItemEnchantments;",
            at = @At("RETURN"))
    private static void bcmmo$redeemAfterUpdate(
            ItemStack stack, Consumer<ItemEnchantments.Mutable> change,
            CallbackInfoReturnable<ItemEnchantments> callback) {
        ForgingBonus.redeem(stack);
    }
}
