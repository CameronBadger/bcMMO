package dev.badger.mcmmo.perk;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The only way the crafting grid is allowed to reach a perk.
 *
 * <p>Taking a piece out of a crafting grid is reached by injecting into the game's own code, and
 * injected code runs in a class the mod does not own, where it cannot be handed anything at
 * startup. This is the handover, exactly as {@code Earned} is for the earning paths: the mod
 * installs the perk once the skills are read, and every call before that quietly does nothing.
 */
public final class Forged {

    private static ForgingPerks forging;

    private Forged() {
    }

    /** Called once, by the mod, after the skills are read. */
    public static void install(ForgingPerks forgingPerks) {
        forging = forgingPerks;
    }

    /** One piece taken out of a crafting grid. */
    public static void crafted(ServerPlayer crafter, ItemStack made) {
        if (forging != null && crafter != null && made != null) {
            forging.crafted(crafter, made);
        }
    }
}
