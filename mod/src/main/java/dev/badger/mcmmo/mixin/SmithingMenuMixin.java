package dev.badger.mcmmo.mixin;

import dev.badger.mcmmo.perk.PerkValues;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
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
 * <p>This is the one perk whose curve approaches certainty without reaching it, which is right
 * here and nowhere else in the mod: a probability genuinely cannot pass one hundred percent.
 */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin {
    // Both are declared final on the superclass, so the mixin has to say so as well.
    @Shadow @Final protected Player player;
    @Shadow @Final protected Container inputSlots;

    @Inject(method = "shrinkStackInSlot", at = @At("HEAD"), cancellable = true)
    private void mcmmo$templateSaver(int slot, CallbackInfo callback) {
        if (!(player instanceof ServerPlayer server)) {
            return;
        }
        ItemStack inSlot = inputSlots.getItem(slot);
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
