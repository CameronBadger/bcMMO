package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.perk.Injected;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Where Tailings actually takes effect: the one call that turns a broken block into drops.
 *
 * <p>This particular overload is the one the game uses when a <em>player</em> breaks a block, and
 * it is the only one that is handed the entity doing the breaking, which is what makes it the right
 * place. Every other way a block can be destroyed goes through a different overload and is left
 * alone, so an explosion, a piston or another mod is never affected by anyone's spoil list.
 *
 * <p>Cancelling here stops the drop and also the block's own experience, which matters for an ore
 * and not at all for the rubble this perk exists for. That is a deliberate consequence rather than
 * an oversight: a player who lists diamond ore as spoil has asked for exactly this, twice.
 *
 * <p>What it does not touch is the mod's own experience. Mining is paid from the block that broke,
 * on a separate event entirely, so voiding a block still levels the skill.
 */
@Mixin(Block.class)
public class BlockDropsMixin {

    @Inject(
            method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/block/entity/BlockEntity;"
                    + "Lnet/minecraft/world/entity/Entity;"
                    + "Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"),
            cancellable = true)
    private static void bcmmo$tailings(BlockState state, Level level, BlockPos pos,
                                       BlockEntity blockEntity, Entity breaker, ItemStack tool,
                                       CallbackInfo callback) {
        if (Injected.voidsDrops(breaker, state)) {
            callback.cancel();
        }
    }
}
