package dev.badger.mcmmo.mixin;

import dev.badger.mcmmo.perk.PerkValues;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Silent Step: the player's footfalls stop being heard.
 *
 * <p>Sculk sensors, shriekers and anything else that listens do not watch the player. They listen
 * for a game event the player gives off, and every one of those passes through this method. So
 * swallowing the two events a footstep produces is the whole perk, and it is exactly what the
 * skill file describes as reducing hearing only.
 *
 * <p>Only stepping and swimming are swallowed. Breaking a block, placing one, opening a chest and
 * fighting all still make noise, because a perk that hid everything would be invisibility rather
 * than a quiet walk.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"), cancellable = true)
    private void mcmmo$silentStep(Holder<GameEvent> event, Entity cause, CallbackInfo callback) {
        if (!((Object) this instanceof ServerPlayer player)) {
            return;
        }
        boolean footfall = event.is(GameEvent.STEP) || event.is(GameEvent.SWIM);
        if (!footfall) {
            return;
        }
        if (PerkValues.rolls(player, "acrobatics", "silent_step")) {
            callback.cancel();
        }
    }
}
