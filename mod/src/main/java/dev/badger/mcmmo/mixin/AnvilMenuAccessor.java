package dev.badger.mcmmo.mixin;

import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reaches the two private things an anvil keeps: its price, and the name typed into it.
 *
 * <p>Both are what Reforge and Disenchant are built on. The typed name is how a player says which
 * enchantment they mean, since a server-side mod cannot put a list on the screen, and the price is
 * how the anvil charges for it: setting that field is enough, because the anvil's own code takes
 * the levels out of the player when the result is collected.
 *
 * <p>This holds no behaviour of its own, exactly as {@link ItemCombinerMenuAccessor} holds none.
 */
@Mixin(AnvilMenu.class)
public interface AnvilMenuAccessor {

    /** The price in experience levels, which the anvil charges when the result is taken. */
    @Accessor("cost")
    DataSlot mcmmo$cost();

    /** Whatever has been typed into the rename box, or an empty string. */
    @Accessor("itemName")
    String mcmmo$itemName();
}
