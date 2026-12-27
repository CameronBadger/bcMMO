package dev.badger.mcmmo.xp;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The only way a mixin is allowed to pay a skill.
 *
 * <p>Brewing, fishing and smithing are all reached by injecting into the game's own code, and
 * injected code runs in classes the mod does not own, where it cannot be handed anything at
 * startup. This is the handover: the mod installs the three earning paths once the skills are
 * loaded, and every call before that quietly does nothing.
 *
 * <p>Doing nothing rather than failing is the rule here, exactly as it is for the perk values. An
 * injection that cannot find its skill must leave the game untouched, never break it.
 */
public final class Earned {

    private static AlchemyXp alchemy;
    private static FishingXp fishing;
    private static SmithingXp smithing;

    private Earned() {
    }

    /** Called once, by the mod, after the skills are read. */
    public static void install(AlchemyXp alchemyXp, FishingXp fishingXp, SmithingXp smithingXp) {
        alchemy = alchemyXp;
        fishing = fishingXp;
        smithing = smithingXp;
    }

    /** One bottle a brewing stand has just finished. */
    public static void brewed(ServerPlayer brewer, ItemStack bottle) {
        if (alchemy != null && brewer != null) {
            alchemy.brewed(brewer, bottle);
        }
    }

    /** One stack reeled in on a rod. */
    public static void caught(ServerPlayer angler, ItemStack catchStack) {
        if (fishing != null && angler != null) {
            fishing.caught(angler, catchStack);
        }
    }

    /** A piece taken from a smithing table, named by the template that made it. */
    public static void smithed(ServerPlayer smith, ItemStack template) {
        if (smithing != null && smith != null) {
            smithing.smithed(smith, template);
        }
    }

    /** A piece taken from an anvil, with what went in and what came out. */
    public static void anvilled(ServerPlayer smith, ItemStack left, ItemStack right,
                                ItemStack result) {
        if (smithing != null && smith != null) {
            smithing.anvilled(smith, left, right, result);
        }
    }

    /** Items taken out of a furnace. */
    public static void smelted(ServerPlayer smith, int howMany) {
        if (smithing != null && smith != null) {
            smithing.smelted(smith, howMany);
        }
    }
}
