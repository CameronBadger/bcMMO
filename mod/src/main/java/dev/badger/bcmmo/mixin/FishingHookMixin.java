package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.perk.Injected;
import dev.badger.bcmmo.xp.Earned;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fishing experience: paid on what the rod actually brought up.
 *
 * <p>There is no event for a catch, and the method that makes one keeps the loot in a local
 * variable, so the only steady way in is to stand in front of the call that rolls the loot table,
 * let it run, read the result, and hand it back untouched. Nothing about the catch changes.
 *
 * <p>Standing in front of the roll rather than the item-spawning that follows it also means every
 * catch is seen exactly once, however many stacks the table produced.
 */
@Mixin(FishingHook.class)
public abstract class FishingHookMixin {

    @Redirect(method = "retrieve",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/storage/loot/LootTable;"
                            + "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)"
                            + "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> bcmmo$fishingCatch(LootTable table, LootParams params) {
        ObjectArrayList<ItemStack> loot = table.getRandomItems(params);

        FishingHook hook = (FishingHook) (Object) this;
        Player owner = hook.getPlayerOwner();
        if (owner instanceof ServerPlayer angler) {
            for (ItemStack caught : loot) {
                Earned.caught(angler, caught);
                Injected.caught(angler, caught);
            }
        }
        return loot;
    }

    /**
     * Shake, at the one moment a rod is reeled in with something hooked on the end of it.
     *
     * <p>Standing in front of the call that drags the hooked thing towards the player, rather than
     * at the top of the method, because everything that decides whether the reel happens at all --
     * the rod still being in hand, the owner still existing, the world being a server world -- has
     * already been decided by the time the game reaches here. A guard that the game itself has
     * already written is a guard that cannot drift out of step with it.
     *
     * <p>Nothing is cancelled and nothing is returned differently. The mob is still pulled, the
     * advancement still fires, and the rod still takes the same wear it always did.
     */
    @Inject(method = "retrieve",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/FishingHook;"
                            + "pullEntity(Lnet/minecraft/world/entity/Entity;)V"))
    private void bcmmo$shake(ItemStack rod, CallbackInfoReturnable<Integer> callback) {
        FishingHook hook = (FishingHook) (Object) this;
        if (hook.getPlayerOwner() instanceof ServerPlayer angler) {
            Injected.hookedEntity(angler, hook.getHookedIn());
        }
    }

    /**
     * Ice Fishing, checked on the bobber's own tick.
     *
     * <p>On the tick rather than on the throw, because in a cold biome the hole freezes over again
     * on its own and the perk has to work every cast rather than once. It costs one block lookup a
     * tick while a rod is out, and nothing at all otherwise.
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void bcmmo$iceFishing(CallbackInfo callback) {
        FishingHook hook = (FishingHook) (Object) this;
        if (!(hook.level() instanceof ServerLevel level)) {
            return;
        }
        if (hook.getPlayerOwner() instanceof ServerPlayer angler) {
            Injected.hookTick(angler, level, hook.blockPosition());
        }
    }
}
