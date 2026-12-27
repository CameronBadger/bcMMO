package dev.badger.mcmmo.mixin;

import dev.badger.mcmmo.xp.Earned;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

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
    private ObjectArrayList<ItemStack> mcmmo$fishingCatch(LootTable table, LootParams params) {
        ObjectArrayList<ItemStack> loot = table.getRandomItems(params);

        FishingHook hook = (FishingHook) (Object) this;
        Player owner = hook.getPlayerOwner();
        if (owner instanceof ServerPlayer angler) {
            for (ItemStack caught : loot) {
                Earned.caught(angler, caught);
            }
        }
        return loot;
    }
}
