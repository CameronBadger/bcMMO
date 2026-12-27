package dev.badger.mcmmo.mixin;

import dev.badger.mcmmo.perk.PerkValues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Soft Boots, second half: a mob is less likely to notice the player at all.
 *
 * <p>Every mob that decides to chase somebody asks this one question first, so this is the single
 * place a reduction in being seen can live. Answering no makes the mob carry on as though the
 * player were not there; it does not make the player invisible, break a fight already under way,
 * or stop a mob that has been hit from hitting back, because a mob with a target it is already
 * angry at does not keep re-asking.
 *
 * <p>The Warden is excluded deliberately. The deep dark is meant to stay frightening, and a perk
 * that quietly defuses it would take away the one place in the game that is.
 */
@Mixin(TargetingConditions.class)
public abstract class TargetingConditionsMixin {
    @Inject(method = "test", at = @At("HEAD"), cancellable = true)
    private void mcmmo$softBoots(ServerLevel level, LivingEntity looker, LivingEntity target,
                                 CallbackInfoReturnable<Boolean> callback) {
        if (!(target instanceof ServerPlayer player) || looker instanceof Warden) {
            return;
        }
        if (PerkValues.rolls(player, "acrobatics", "soft_boots")) {
            callback.setReturnValue(false);
        }
    }
}
