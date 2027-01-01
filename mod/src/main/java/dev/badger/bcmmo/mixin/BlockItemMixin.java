package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.xp.PlacedBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Where a placed block is recorded: the game's own placement, after it has already worked.
 *
 * <p>Fabric has no "a block was placed" event, and the mod used to guess by watching where a
 * player aimed a block item. That guessed wrong in both directions: a click that placed nothing
 * still left a mark, and a mark was the only evidence, so breaking that spot later paid nothing
 * for no visible reason.
 *
 * <p>This is the one method the game calls to actually put a placed block into the world, and it
 * returns whether that worked, so there is nothing left to guess. The position comes off the
 * context the game itself has already corrected, which is the same position the block now
 * occupies.
 *
 * <p>One class in the game overrides this, the item behind tall grass and double flowers, and it
 * calls this implementation for the lower half and returns its answer, so it is covered too. Only
 * the lower half is marked, which is the half that exists as far as any skill here is concerned.
 *
 * <p>Nothing is cancelled and nothing is returned differently. A failure inside the mod's own
 * bookkeeping must never stop a player placing a block.
 */
@Mixin(BlockItem.class)
public class BlockItemMixin {

    @Inject(
            method = "placeBlock(Lnet/minecraft/world/item/context/BlockPlaceContext;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;)Z",
            at = @At("RETURN"))
    private void bcmmo$markPlaced(BlockPlaceContext context, BlockState state,
                                  CallbackInfoReturnable<Boolean> callback) {
        if (Boolean.TRUE.equals(callback.getReturnValue())) {
            PlacedBlocks.mark(context.getLevel(), context.getClickedPos());
        }
    }
}
