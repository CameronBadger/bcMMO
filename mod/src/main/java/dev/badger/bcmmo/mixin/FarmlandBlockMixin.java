package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.perk.PerkValues;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Soft Boots, first half: a player with the perk does not trample crops.
 *
 * <p>Landing on farmland turns it back to dirt and destroys whatever was planted. There is no
 * event for it, because from the game's point of view nothing was broken: the block simply became
 * a different block. So the only way to stop it is to stop the method that does it.
 *
 * <p>Cancelled outright rather than rolled for, because a perk that saves a crop nine times in
 * ten still means a player cannot walk across their own field. The perk's percentage governs the
 * sight half instead, which is a thing a number can usefully describe.
 */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin {
    @Inject(method = "fallOn", at = @At("HEAD"), cancellable = true)
    private void bcmmo$softBoots(Level level, BlockState state, BlockPos pos, Entity entity,
                                 double fallDistance, CallbackInfo callback) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) {
            return;
        }
        if (PerkValues.of(player, "acrobatics", "soft_boots") <= 0.0) {
            return;
        }
        // The fall still happened, so fall damage is unaffected: only the farmland is spared.
        callback.cancel();
    }
}
