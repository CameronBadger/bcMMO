package dev.badger.bcmmo.perk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The only way the game's own code is allowed to reach a perk.
 *
 * <p>Several perks hang off moments the game gives a mod no event for: a piece taken out of a
 * crafting grid, a bottle finished in a brewing stand, a catch coming off a hook, an item pulled
 * out of a furnace, a bobber ticking in the world. All of those are reached by injecting into
 * classes the mod does not own, and injected code cannot be handed anything at startup.
 *
 * <p>This is the handover, and the twin of {@code Earned}, which does the same for the earning
 * paths. The mod installs everything once the skills are read; every call before that quietly does
 * nothing, which is the rule throughout this mod. An injection that cannot find what it needs must
 * leave the game untouched, never break it.
 */
public final class Injected {

    private static ForgingPerks forging;
    private static Treasure treasure;
    private static IceFishing iceFishing;
    private static PotionPerks potions;
    private static Tailings tailings;
    private static Shake shake;

    private Injected() {
    }

    /** Called once, by the mod, after the skills are read. */
    public static void install(ForgingPerks forgingPerks, Treasure treasurePerks,
                               IceFishing iceFishingPerk, PotionPerks potionPerks,
                               Tailings tailingsPerk, Shake shakePerk) {
        forging = forgingPerks;
        treasure = treasurePerks;
        iceFishing = iceFishingPerk;
        potions = potionPerks;
        tailings = tailingsPerk;
        shake = shakePerk;
    }

    /** One piece taken out of a crafting grid. */
    public static void crafted(ServerPlayer crafter, ItemStack made) {
        if (forging != null && crafter != null && made != null) {
            forging.crafted(crafter, made);
        }
    }

    /** Items taken out of a furnace. */
    public static void smelted(ServerPlayer smith, int howMany) {
        if (forging != null && smith != null && howMany > 0) {
            forging.smelted(smith, howMany);
        }
    }

    /** One stack reeled in on a rod. */
    public static void caught(ServerPlayer angler, ItemStack catchStack) {
        if (treasure != null && angler != null && catchStack != null) {
            treasure.caught(angler, catchStack);
        }
    }

    /** A rod being reeled in with something hooked on the end of it. */
    public static void hookedEntity(ServerPlayer angler, Entity hooked) {
        if (shake != null && angler != null && hooked != null) {
            shake.hooked(angler, hooked);
        }
    }

    /** One tick of a bobber sitting in the world. */
    public static void hookTick(ServerPlayer angler, ServerLevel level, BlockPos at) {
        if (iceFishing != null && angler != null && level != null && at != null) {
            iceFishing.onHookTick(angler, level, at);
        }
    }

    /** A crafted result has been taken out of the grid: announce it, and reset the coin toss. */
    public static void craftTaken(ServerPlayer crafter, ItemStack taken) {
        if (forging != null && crafter != null && taken != null) {
            forging.craftTaken(crafter, taken);
        }
    }

    /** One bottle a brewing stand has just finished. */
    public static void brewed(ServerPlayer brewer, ItemStack bottle) {
        if (potions != null && brewer != null && bottle != null) {
            potions.brewed(brewer, bottle);
        }
    }

    /**
     * Whether this block, broken by this entity, should yield nothing at all.
     *
     * <p>Asked from inside the game's own drop code, on every block every player breaks, which is
     * why it answers on the first cheap test it can. Anything that is not a player breaking a block
     * is not this perk's business and leaves immediately.
     */
    public static boolean voidsDrops(Entity breaker, BlockState state) {
        if (tailings == null || state == null) {
            return false;
        }
        return breaker instanceof ServerPlayer player && tailings.voids(player, state);
    }
}
