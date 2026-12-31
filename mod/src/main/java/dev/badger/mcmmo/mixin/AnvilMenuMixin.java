package dev.badger.mcmmo.mixin;

import dev.badger.mcmmo.perk.AnvilWork;
import dev.badger.mcmmo.perk.Injected;
import dev.badger.mcmmo.xp.Earned;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Smithing experience from an anvil.
 *
 * <p>Read before the anvil consumes anything, because what was put in is what says whether this
 * was a repair, a combination of two enchanted items, or a book being applied - and the amount
 * mended can only be worked out by comparing the item that went in with the one coming out.
 *
 * <p>The two input slots are reached through {@link ItemCombinerMenuAccessor}, since the anvil
 * inherits them from the same base the smithing table does.
 *
 * <p>Smithing's two anvil jobs, Reforge and Disenchant, also live here, because the anvil is where
 * they happen. Neither combination means anything to a vanilla anvil, so the result it builds is
 * empty and this writes one in afterwards; the price goes into the anvil's own cost field, which
 * means the anvil's own code takes the levels when the result is collected. The outcome of a
 * reforge is rolled on the way out rather than in the preview, since the preview is rebuilt on
 * every keystroke and rolling there would be a free re-roll.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    @Inject(method = "onTake", at = @At("HEAD"))
    private void mcmmo$anvilWork(Player player, ItemStack result, CallbackInfo callback) {
        if (!(player instanceof ServerPlayer smith)) {
            return;
        }
        Container inputs = ((ItemCombinerMenuAccessor) (Object) this).mcmmo$inputSlots();
        Earned.anvilled(smith, inputs.getItem(0), inputs.getItem(1), result);
        // Read before the anvil clears its slots, and applied to the very stack now in the
        // player's hands.
        Injected.anvilTaken(smith, result, inputs.getItem(0), inputs.getItem(1),
                ((AnvilMenuAccessor) (Object) this).mcmmo$itemName());
    }

    /**
     * Offers a Reforge or a Disenchant where the anvil itself found nothing to offer.
     *
     * <p>At every exit rather than at the tail. The anvil leaves its result method by five
     * different returns depending on what it made of the inputs, and the combinations these two
     * perks use are exactly the ones it gives up on early, so an injection at the tail alone would
     * never run. Each exit has already set the result slot by the time this sees it, so anything
     * the anvil can do itself still stands and this only fills a slot the anvil left empty.
     *
     * <p>It also broadcasts the change itself, because only the last of those five exits does.
     */
    @Inject(method = "createResult", at = @At("RETURN"))
    private void mcmmo$anvilJobs(CallbackInfo callback) {
        ItemCombinerMenuAccessor combiner = (ItemCombinerMenuAccessor) (Object) this;
        if (!(combiner.mcmmo$player() instanceof ServerPlayer smith)) {
            return;
        }
        Container inputs = combiner.mcmmo$inputSlots();
        AnvilMenuAccessor anvil = (AnvilMenuAccessor) (Object) this;

        AnvilWork.Preview offer = Injected.anvilPreview(smith,
                inputs.getItem(0), inputs.getItem(1), anvil.mcmmo$itemName());
        if (offer == null) {
            return;
        }
        combiner.mcmmo$resultSlots().setItem(0, offer.result());
        anvil.mcmmo$cost().set(offer.cost());
        ((AbstractContainerMenu) (Object) this).broadcastChanges();
    }
}
