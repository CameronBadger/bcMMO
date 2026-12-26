package dev.badger.mcmmo.perk;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A readout of what each hit actually paid, for the perks that cannot be seen working.
 *
 * <p>Six perks change how hard a blow lands, and they were built to be indistinguishable from an
 * ordinary blow. That is what the design asked for, and it is also why none of them can be
 * confirmed by eye: a perk that never fires looks exactly like a perk that is merely rare. This
 * prints one line per hit naming every perk that was considered, the chance it was rolled against
 * and what it did, so a silent failure cannot hide behind bad luck.
 *
 * <p>It is off for everyone until a player turns it on, and it is a diagnostic rather than a
 * feature: nothing about the game changes when it is on.
 *
 * <p>One line is gathered per tick and sent at the end of it, after the booked damage has been
 * applied, so a single line carries both what each perk decided and what actually arrived.
 */
public final class PerkLog {
    private static final Set<UUID> WATCHING = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, List<String>> PENDING = new HashMap<>();

    private PerkLog() {
    }

    public static boolean watching(ServerPlayer player) {
        return WATCHING.contains(player.getUUID());
    }

    public static void setWatching(ServerPlayer player, boolean on) {
        if (on) {
            WATCHING.add(player.getUUID());
        } else {
            WATCHING.remove(player.getUUID());
            PENDING.remove(player.getUUID());
        }
    }

    public static void forget(UUID playerId) {
        WATCHING.remove(playerId);
        PENDING.remove(playerId);
    }

    /** Adds one note to the line being built for this player. Does nothing when off. */
    public static void note(ServerPlayer player, String note) {
        if (!WATCHING.contains(player.getUUID())) {
            return;
        }
        PENDING.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).add(note);
    }

    /** Two decimal places, so a tiny contribution reads as a number rather than as zero. */
    public static String amount(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    /** A chance, written the way the skill files write it. */
    public static String chance(double percent) {
        return String.format(Locale.ROOT, "%.1f%%", percent);
    }

    /**
     * Sends this tick's line, if there is one.
     *
     * <p>Must run last in the tick, after the booked damage has been applied, so that what landed
     * is on the same line as what was decided.
     */
    public static void tick(MinecraftServer server) {
        if (PENDING.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, List<String>>> entries = PENDING.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<UUID, List<String>> pending = entries.next();
            ServerPlayer player = server.getPlayerList().getPlayer(pending.getKey());
            if (player != null && !pending.getValue().isEmpty()) {
                String line = String.join("  |  ", pending.getValue());
                player.sendSystemMessage(
                        Component.literal(line).withStyle(ChatFormatting.DARK_AQUA));
            }
            entries.remove();
        }
    }
}
