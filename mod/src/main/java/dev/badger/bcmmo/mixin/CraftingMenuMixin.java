package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.perk.Injected;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Where a crafted piece is marked: while it is still sitting in the result slot.
 *
 * <p><b>This exists because of a real bug, and the bug is worth stating.</b> The mod used to mark a
 * crafted piece when the result was taken, on the reasonable assumption that the stack handed over
 * at that moment is the one the player walks away with. That is true of an ordinary click and false
 * of a shift-click. Shift-clicking runs the game's quick-move, which calls
 * {@code moveItemStackTo} <em>first</em> - emptying the result stack into the inventory - and only
 * afterwards calls {@code onTake} with a stack that has already been drained. A mark applied then
 * went onto a husk, and the player received an unmarked tool. Reported from play as "shift-click
 * skips it", and that is exactly what it did.
 *
 * <p>There is no hook that runs once per craft before the move, because for a shift-click the move
 * is the first thing that happens. So anything that edits the item has to be on the item
 * beforehand, which means marking it while it is still in the result slot - here.
 *
 * <p>This is the one method both crafting grids share. The small grid in the inventory and the
 * crafting table both call it to work out what their result should be, so one injection covers
 * every crafting grid in the game.
 *
 * <p>It runs on every change to the grid rather than once per craft, which puts two requirements on
 * everything called from here: it must be cheap, and it must be safe to repeat. Marking is both -
 * it adds to a set and skips lore lines already present. Forging Mastery's coin toss is neither, so
 * its outcome is remembered against the player until the result is taken, and jiggling the grid
 * gets the same answer rather than a new roll.
 */
@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin {

    @Inject(
            method = "slotChangedCraftingGrid(Lnet/minecraft/world/inventory/AbstractContainerMenu;"
                    + "Lnet/minecraft/server/level/ServerLevel;"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/inventory/CraftingContainer;"
                    + "Lnet/minecraft/world/inventory/ResultContainer;"
                    + "Lnet/minecraft/world/item/crafting/RecipeHolder;)V",
            at = @At("RETURN"))
    private static void bcmmo$markResult(
            AbstractContainerMenu menu, ServerLevel level, Player player,
            CraftingContainer grid, ResultContainer result,
            RecipeHolder<CraftingRecipe> recipe, CallbackInfo callback) {
        if (!(player instanceof ServerPlayer crafter)) {
            return;
        }
        ItemStack made = result.getItem(0);
        if (!made.isEmpty()) {
            Injected.crafted(crafter, made);
        }
    }
}
