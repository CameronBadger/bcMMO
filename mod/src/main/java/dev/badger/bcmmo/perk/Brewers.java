package dev.badger.bcmmo.perk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Who last opened each brewing stand, so Catalysis knows whose level to use.
 *
 * <p>A brewing stand counts down on its own and keeps no record of who filled it. Alchemy is a
 * player's skill, so the perk needs a player, and the fairest answer available is the last person
 * to open that stand. A stand nobody has touched since the server started brews at the ordinary
 * speed, which is the right default: a perk that silently sped up somebody else's brewery would
 * be worse than one that occasionally does nothing.
 *
 * <p>Held in memory and keyed by world and position. A restart forgets it, and the next time the
 * player opens the stand it is remembered again.
 */
public final class Brewers {
    /** Beyond this many stands, the oldest records are dropped rather than growing for ever. */
    private static final int REMEMBER_AT_MOST = 2048;

    private static final Map<String, UUID> LAST_OPENED = new HashMap<>();

    /** True while Catalysis is running the stand forward, so its own ticks are not sped up again. */
    private static boolean catalysing;

    private Brewers() {
    }

    public static void opened(Level level, BlockPos pos, ServerPlayer player) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (LAST_OPENED.size() >= REMEMBER_AT_MOST) {
            LAST_OPENED.clear();
        }
        LAST_OPENED.put(key(server, pos), player.getUUID());
    }

    /** The player who last opened this stand and is still online, or null. */
    public static ServerPlayer at(ServerLevel level, BlockPos pos) {
        UUID id = LAST_OPENED.get(key(level, pos));
        if (id == null) {
            return null;
        }
        return level.getServer().getPlayerList().getPlayer(id);
    }

    /**
     * Runs the given extra ticks with the guard raised.
     *
     * <p>Without this the extra tick would re-enter the perk and speed itself up again, and a
     * brew would finish in one tick however small the bonus. The guard makes the recursion
     * exactly one level deep.
     */
    public static void whileCatalysing(Runnable extraTicks) {
        if (catalysing) {
            return;
        }
        catalysing = true;
        try {
            extraTicks.run();
        } finally {
            catalysing = false;
        }
    }

    /** True while the extra ticks are running. */
    public static boolean isCatalysing() {
        return catalysing;
    }

    public static void clearAll() {
        LAST_OPENED.clear();
    }

    private static String key(ServerLevel level, BlockPos pos) {
        return level.dimension().identifier() + "@" + pos.asLong();
    }
}
