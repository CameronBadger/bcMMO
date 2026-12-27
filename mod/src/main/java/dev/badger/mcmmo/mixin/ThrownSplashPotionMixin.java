package dev.badger.mcmmo.mixin;

import dev.badger.mcmmo.perk.PerkValues;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Stable Mixture: a splash potion keeps its strength out to the edge of its cloud.
 *
 * <p>Vanilla weakens a splash potion with distance, so somebody standing at the rim of the cloud
 * gets a fraction of the effect. The skill file names how much of that falloff is removed, and at
 * one hundred percent a splash potion is full strength anywhere it reaches.
 *
 * <p>Nothing in the game does this. Lingering potions spread an effect over time, and Redstone
 * lengthens a duration, but neither flattens the falloff, so the perk adds a behaviour rather
 * than replacing an enchantment.
 *
 * <p>The game works the falloff out as a fraction between nought and one and multiplies the
 * effect by it. This lifts that fraction towards one by the perk's share, so the perk can only
 * ever make a potion stronger than vanilla at the rim, never weaker, and never stronger than a
 * direct hit.
 */
@Mixin(ThrownSplashPotion.class)
public abstract class ThrownSplashPotionMixin {
    // The method stores exactly two doubles: the squared distance, then the falloff the
    // game calls "scale". The falloff is therefore the second, which is ordinal 1.
    @ModifyVariable(method = "onHitAsPotion", at = @At("STORE"), ordinal = 1)
    private double mcmmo$stableMixture(double scale) {
        if (!(((ThrownSplashPotion) (Object) this).getOwner() instanceof ServerPlayer thrower)) {
            return scale;
        }
        double removed = PerkValues.of(thrower, "alchemy", "stable_mixture");
        if (removed <= 0.0 || scale >= 1.0) {
            return scale;
        }
        double share = Math.min(removed, 100.0) / 100.0;
        return scale + (1.0 - scale) * share;
    }
}
