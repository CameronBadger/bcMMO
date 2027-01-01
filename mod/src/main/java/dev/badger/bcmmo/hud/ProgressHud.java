package dev.badger.bcmmo.hud;

import com.mojang.serialization.Codec;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.player.PlayerSkills;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The progress line above the hotbar.
 *
 * <p>A player crossing a hillside breaks stone, then dirt, then grass inside a few seconds, and
 * those are three separate skills. A line that flipped to whichever block was hit last would be
 * unreadable, so one skill holds the line while the others earn quietly in the background. When
 * the hold runs out the line goes to whatever the player is actually doing at that moment, and if
 * they have stopped doing anything it is simply left to fade.
 *
 * <p>Everything here is server-side. The game already draws text above the hotbar on request, so
 * no client mod is needed and nobody has to install anything.
 */
public final class ProgressHud {
    /**
     * How long one skill keeps the line after its last block or hit.
     *
     * <p>Eight seconds is long enough to cross stone into dirt into grass without the line
     * flickering between three skills.
     */
    private static final long HOLD_TICKS = 8 * 20;

    /**
     * How recently another skill must have been used to take the line over when the hold ends.
     *
     * <p>This is the test that tells "still digging dirt" apart from "stopped altogether". Inside
     * the window the line hands over; outside it the line is dropped and fades.
     */
    private static final long HANDOVER_TICKS = 3 * 20;

    /**
     * How often the line is sent again while a skill holds it.
     *
     * <p>The game fades text above the hotbar roughly three seconds after it arrives, so it has to
     * be re-sent to stay put. Once a second looks steady and costs almost nothing, and it also
     * caps the update rate, which matters because a single Vein Miner swing can break 256 blocks.
     */
    private static final long REFRESH_TICKS = 20;

    private static final int BAR_CELLS = 10;
    private static final String FILLED = "\u2588";
    private static final String EMPTY = "\u2591";

    /** Whether a player wants the line at all. Saved with the player, like their levels. */
    public static final Identifier DISPLAY_ATTACHMENT =
            // Still mcmmo_fabric after the rename to bcMMO: this string is in every save
            // file, and changing it would hide saved data rather than rename it.
            Identifier.fromNamespaceAndPath("mcmmo_fabric", "progress_display");

    private static final Map<UUID, Watch> WATCHES = new ConcurrentHashMap<>();

    private static AttachmentType<Boolean> showing;

    /**
     * Our own tick clock.
     *
     * <p>Counting ticks ourselves keeps this class independent of how a player reaches the server
     * object, and both the counter and every reader of it run on the server thread.
     */
    private static long ticks;

    private ProgressHud() {
    }

    public static void register() {
        showing = AttachmentRegistry.create(DISPLAY_ATTACHMENT, builder -> builder
                .persistent(Codec.BOOL)
                .copyOnDeath()
                .initializer(() -> Boolean.TRUE));

        ServerTickEvents.END_SERVER_TICK.register(ProgressHud::tick);
        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> WATCHES.remove(handler.getPlayer().getUUID()));
    }

    private static AttachmentType<Boolean> showing() {
        if (showing == null) {
            throw new IllegalStateException("ProgressHud.register() has not run yet");
        }
        return showing;
    }

    public static boolean isShowing(ServerPlayer player) {
        return player.getAttachedOrCreate(showing());
    }

    public static void setShowing(ServerPlayer player, boolean show) {
        player.setAttached(showing(), show);
        if (!show) {
            WATCHES.remove(player.getUUID());
        }
    }

    /**
     * Records that a skill just earned something.
     *
     * <p>Called for every award, so it covers blocks, combat and the operator commands alike. A
     * skill that is not the one holding the line only has its time of last use written down: it
     * keeps earning, and it waits its turn.
     */
    public static void activity(ServerPlayer player, SkillDefinition skill) {
        if (!isShowing(player)) {
            return;
        }

        Watch watch = WATCHES.computeIfAbsent(player.getUUID(), id -> new Watch());
        watch.lastActive.put(skill, ticks);

        if (watch.shown == null) {
            watch.shown = skill;
            watch.holdUntil = ticks + HOLD_TICKS;
            send(player, watch);
        } else if (watch.shown == skill) {
            watch.holdUntil = ticks + HOLD_TICKS;
            watch.dirty = true;
        }
    }

    private static void tick(MinecraftServer server) {
        ticks++;
        if (WATCHES.isEmpty()) {
            return;
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Watch watch = WATCHES.get(player.getUUID());
            if (watch == null || watch.shown == null) {
                continue;
            }

            if (ticks >= watch.holdUntil) {
                SkillDefinition next = stillBusyWith(watch);
                if (next == null) {
                    // Nothing is happening. The line is simply not sent again, and the game
                    // fades it out by itself a moment later.
                    watch.shown = null;
                    continue;
                }
                watch.shown = next;
                watch.holdUntil = ticks + HOLD_TICKS;
                watch.dirty = true;
            }

            if (watch.dirty || ticks - watch.lastSent >= REFRESH_TICKS) {
                send(player, watch);
            }
        }
    }

    /** The most recently used skill, if the player is still doing something right now. */
    private static SkillDefinition stillBusyWith(Watch watch) {
        SkillDefinition best = null;
        long bestAt = Long.MIN_VALUE;
        for (Map.Entry<SkillDefinition, Long> entry : watch.lastActive.entrySet()) {
            long at = entry.getValue();
            if (ticks - at <= HANDOVER_TICKS && at > bestAt) {
                best = entry.getKey();
                bestAt = at;
            }
        }
        return best;
    }

    private static void send(ServerPlayer player, Watch watch) {
        player.sendOverlayMessage(line(player, watch.shown));
        watch.lastSent = ticks;
        watch.dirty = false;
    }

    /**
     * One line, for example {@code Mining 150 ######---- 8,430 / 17,000}, with the bar drawn in
     * block characters and nothing in it that {@code /skills} does not already report.
     */
    private static Component line(ServerPlayer player, SkillDefinition skill) {
        double total = PlayerSkills.total(player, skill);
        int level = skill.xp.levelFor(total);
        double into = skill.xp.xpIntoLevel(total);
        double needed = skill.xp.xpForNextLevel(total);

        int filled = needed <= 0.0
                ? BAR_CELLS
                : (int) Math.round(BAR_CELLS * Math.min(1.0, Math.max(0.0, into / needed)));

        MutableComponent bar = Component.literal(FILLED.repeat(filled))
                .withStyle(ChatFormatting.GREEN);
        if (filled < BAR_CELLS) {
            bar.append(Component.literal(EMPTY.repeat(BAR_CELLS - filled))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        return Component.literal(skill.displayName + " " + level + " ")
                .withStyle(ChatFormatting.WHITE)
                .append(bar)
                .append(Component.literal(
                                String.format(Locale.ROOT, " %,.0f / %,.0f", into, needed))
                        .withStyle(ChatFormatting.GRAY));
    }

    /** What one player's line is currently doing. Forgotten when they disconnect. */
    private static final class Watch {
        /** When each skill last earned anything, in our own ticks. */
        private final Map<SkillDefinition, Long> lastActive = new HashMap<>();

        private SkillDefinition shown;
        private long holdUntil;
        private long lastSent;
        private boolean dirty;
    }
}
