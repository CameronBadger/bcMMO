package dev.badger.bcmmo.mixin;

import dev.badger.bcmmo.perk.PerkValues;
import dev.badger.bcmmo.xp.Earned;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Template Saver: a smithing template sometimes survives being used.
 *
 * <p>The smithing table consumes all three of its inputs when the result is taken, by shrinking
 * each slot in turn. Skipping that shrink for the template slot is the whole perk.
 *
 * <p>The slot is identified by what is in it rather than by its number: a smithing template is the
 * only input that carries the game's trim-material-or-upgrade marker, so matching on the item is
 * steadier than trusting a slot index to stay where it is between versions.
 *
 * <p>The player and the input slots are read through {@link ItemCombinerMenuAccessor}, because the
 * smithing menu inherits both rather than declaring them, and a mixin cannot shadow a field its
 * target does not declare.
 *
 * <p>This is the one perk whose curve approaches certainty without reaching it, which is right
 * here and nowhere else in the mod: a probability genuinely cannot pass one hundred percent.
 */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin {

    /**
     * Smithing experience, paid when the finished piece is taken.
     *
     * <p>Read at the start, before the table consumes its inputs, because the template still in
     * the slot is what says whether this was a netherite upgrade or an armour trim. Those are the
     * two biggest payouts in the skill and the data gives them separate figures.
     */
    @Inject(method = "onTake", at = @At("HEAD"))
    private void bcmmo$smithed(Player player, ItemStack result, CallbackInfo callback) {
        if (!(player instanceof ServerPlayer smith)) {
            return;
        }
        Container inputs = ((ItemCombinerMenuAccessor) (Object) this).bcmmo$inputSlots();
        Earned.smithed(smith, inputs.getItem(0));
    }

    @Inject(method = "shrinkStackInSlot", at = @At("HEAD"), cancellable = true)
    private void bcmmo$templateSaver(int slot, CallbackInfo callback) {
        ItemCombinerMenuAccessor menu = (ItemCombinerMenuAccessor) (Object) this;
        if (!(menu.bcmmo$player() instanceof ServerPlayer server)) {
            return;
        }
        ItemStack inSlot = menu.bcmmo$inputSlots().getItem(slot);
        if (inSlot.isEmpty() || !isTemplate(inSlot)) {
            return;
        }
        if (PerkValues.rolls(server, "smithing", "template_saver")) {
            callback.cancel();
        }
    }

    /**
     * Whether this stack is a smithing template.
     *
     * <p>Matched on the registered name's ending, the same way every other tool test in this mod
     * works, because recent versions describe an item with data components rather than a class
     * per item and there is no SmithingTemplateItem left to test against.
     */
    private static boolean isTemplate(ItemStack stack) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(stack.getItem()).getPath().endsWith("smithing_template");
    }
}
