package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.xp.PlacedBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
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

    /**
     * Lets a placed spawner keep the spawn data it was carrying.
     *
     * <p>This is the fault behind "the spawner dropped empty", and the item was never the problem.
     * Silk Touch II saves the block entity onto the item correctly; the game then throws it away on
     * the way back into the world. Six block entity types are on a list the game calls
     * OP_ONLY_CUSTOM_DATA, and the mob spawner is one of them: for those, saved data is only
     * applied when the placing player may use game master blocks, which on a survival server means
     * nobody. The data sat on the item, unread, and a default spawner was placed instead — a pig
     * spawner, since that is what a spawner with nothing in it spawns.
     *
     * <p>So the check is answered as though the spawner were not on that list. This is the narrowest
     * change that makes the perk work: every other type on the list, command blocks and the trial
     * spawner included, still answers for itself.
     *
     * <p>It does mean any player may place a spawner that carries data, not only an operator. That
     * is the mechanic working as intended rather than a hole in it — on this server the only way to
     * hold such an item is to have earned Forging Mastery and enchanted a pickaxe to Silk Touch II,
     * and a player who has done that is meant to be able to put the spawner back down.
     */
    @Redirect(
            method = "updateCustomBlockEntityTag(Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/entity/BlockEntityType;"
                            + "onlyOpCanSetNbt()Z"))
    private static boolean bcmmo$spawnersKeepTheirData(BlockEntityType<?> type) {
        if (type == BlockEntityTypes.MOB_SPAWNER) {
            return false;
        }
        return type.onlyOpCanSetNbt();
    }
}
