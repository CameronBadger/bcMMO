package dev.badger.mcmmo.xp;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Smithing earns from deliberate work: the smithing table, the anvil, and a little from smelting.
 *
 * <p>The division is the whole point of the skill. A netherite upgrade or an armour trim is a
 * decision a player makes once per piece of gear and pays the most; combining enchantments at an
 * anvil pays well; repairing pays by the durability actually restored, so topping up an almost
 * undamaged tool is worth almost nothing; and smelting pays a little, fading away entirely as the
 * skill grows so that a furnace array cannot carry it.
 */
public final class SmithingXp {

    private final ActionXp actions;

    public SmithingXp(ActionXp actions) {
        this.actions = actions;
    }

    /**
     * A finished piece taken from a smithing table.
     *
     * @param template what was in the template slot, which is what says upgrade from trim
     */
    public void smithed(ServerPlayer smith, ItemStack template) {
        if (template.isEmpty()) {
            return;
        }
        String item = BuiltInRegistries.ITEM.getKey(template.getItem()).getPath();
        if (item.equals("netherite_upgrade_smithing_template")) {
            actions.pay(smith, "smithing", "netherite_upgrade", 1.0);
        } else if (item.endsWith("armor_trim_smithing_template")) {
            actions.pay(smith, "smithing", "apply_armour_trim", 1.0);
        }
    }

    /**
     * A finished piece taken from an anvil.
     *
     * <p>Three things can happen at an anvil at once, and each is paid for what it did. Renaming
     * alone pays nothing, because nothing was made or mended.
     *
     * @param left      what was in the left slot before the result was taken
     * @param right     what was in the right slot before the result was taken
     * @param result    what the player took
     */
    public void anvilled(ServerPlayer smith, ItemStack left, ItemStack right, ItemStack result) {
        if (left.isEmpty() || result.isEmpty()) {
            return;
        }

        // Durability actually restored, which is the data's own rule for repairs: a trivial
        // top-up restores almost nothing and is paid almost nothing.
        int mended = left.getDamageValue() - result.getDamageValue();
        if (mended > 0) {
            actions.pay(smith, "smithing", "anvil_repair_per_durability_point", mended);
        }

        if (right.isEmpty()) {
            return;
        }
        boolean rightIsBook = BuiltInRegistries.ITEM.getKey(right.getItem()).getPath()
                .equals("enchanted_book");
        if (rightIsBook) {
            actions.pay(smith, "smithing", "apply_enchanted_book", 1.0);
        } else if (isEnchanted(left) && isEnchanted(right)) {
            actions.pay(smith, "smithing", "combine_enchanted_items", 1.0);
        }
    }

    /** Items taken out of a furnace. Pays per item, and fades to nothing as the skill grows. */
    public void smelted(ServerPlayer smith, int howMany) {
        if (howMany <= 0) {
            return;
        }
        actions.pay(smith, "smithing", "smelt_one_item", howMany);
    }

    private static boolean isEnchanted(ItemStack stack) {
        return stack.has(DataComponents.ENCHANTMENTS)
                && !stack.getOrDefault(DataComponents.ENCHANTMENTS,
                        net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).isEmpty();
    }
}
