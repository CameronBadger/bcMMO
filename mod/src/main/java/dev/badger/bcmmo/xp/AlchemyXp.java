package dev.badger.bcmmo.xp;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

/**
 * Alchemy earns when a brewing stand finishes, paid on what came out of it.
 *
 * <p>The figures add up rather than compete, which is how the data reads: a potion is worth
 * something for being a potion at all, more for carrying an effect, more again for being extended
 * or amplified, and more for being throwable. A strong splash potion of healing is therefore paid
 * as an effect potion, an amplified one, and a splash one, all three at once.
 *
 * <p>Payment is for the brew, not for the bottle being drunk, so a brewer who stockpiles is paid
 * the same as one who drinks. A stand holding three bottles pays three times, because it did
 * three bottles' worth of work.
 */
public final class AlchemyXp {

    /** Potions that carry no effect: the four rungs on the way to a real potion. */
    private static final String[] BASE_POTIONS = {"water", "mundane", "thick", "awkward"};

    private final ActionXp actions;

    public AlchemyXp(ActionXp actions) {
        this.actions = actions;
    }

    /** One bottle that a stand has just finished. */
    public void brewed(ServerPlayer brewer, ItemStack bottle) {
        if (bottle.isEmpty()) {
            return;
        }

        String item = BuiltInRegistries.ITEM.getKey(bottle.getItem()).getPath();
        boolean throwable = item.equals("splash_potion") || item.equals("lingering_potion");
        if (!throwable && !item.equals("potion")) {
            return;
        }

        PotionContents contents = bottle.get(DataComponents.POTION_CONTENTS);
        String potion = contents == null
                ? ""
                : contents.potion().map(holder -> holder.getRegisteredName()).orElse("");
        boolean hasEffect = !potion.isEmpty() && !isBasePotion(potion)
                || (contents != null && !contents.customEffects().isEmpty());

        actions.pay(brewer, "alchemy", "brew_base_potion", 1.0);
        if (hasEffect) {
            actions.pay(brewer, "alchemy", "brew_effect_potion", 1.0);
        }
        if (name(potion).startsWith("long_")) {
            actions.pay(brewer, "alchemy", "brew_extended", 1.0);
        }
        if (name(potion).startsWith("strong_")) {
            actions.pay(brewer, "alchemy", "brew_amplified", 1.0);
        }
        if (throwable) {
            actions.pay(brewer, "alchemy", "brew_splash_or_lingering", 1.0);
        }
        // A potion from a datapack or another mod is worth more because somebody had to set it up
        // and it cannot be brewed by accident.
        if (!potion.isEmpty() && !potion.startsWith("minecraft:")) {
            actions.pay(brewer, "alchemy", "brew_non_vanilla", 1.0);
        }
    }

    /** The potion's own name, without whoever it belongs to. */
    private static String name(String potion) {
        int colon = potion.indexOf(':');
        return colon < 0 ? potion : potion.substring(colon + 1);
    }

    private static boolean isBasePotion(String potion) {
        String name = name(potion);
        for (String base : BASE_POTIONS) {
            if (name.equals(base)) {
                return true;
            }
        }
        return false;
    }
}
