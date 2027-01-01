package dev.badger.bcmmo.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ResultContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reaches the two fields the smithing table inherits rather than declares.
 *
 * <p>The smithing menu keeps neither the player nor the input slots itself; both live on the
 * shared two-input-menu base that the anvil also uses. A mixin can only shadow a field the class
 * it targets actually declares, so asking for them from a mixin on the smithing menu fails at load
 * with "field player was not located". An accessor on the class that does declare them is the
 * supported way across, and it costs nothing at runtime: each call compiles to the same field read
 * the game's own code does.
 *
 * <p>This holds no behaviour of its own. It exists only so {@link SmithingMenuMixin} can see what
 * it needs.
 */
@Mixin(ItemCombinerMenu.class)
public interface ItemCombinerMenuAccessor {

    /** The player who has the menu open. */
    @Accessor("player")
    Player bcmmo$player();

    /** The menu's input slots, template included. */
    @Accessor("inputSlots")
    Container bcmmo$inputSlots();

    /**
     * The one output slot.
     *
     * <p>Needed so that Reforge and Disenchant can put something in it. An anvil builds its own
     * result and finds nothing for either of those combinations, so the only way to offer one is
     * to write it in afterwards.
     */
    @Accessor("resultSlots")
    ResultContainer bcmmo$resultSlots();
}
