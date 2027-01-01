package dev.badger.bcmmo.perk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.player.PlayerSkills;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Mining, Tailings: block types the player has declared as spoil, which yield nothing.
 *
 * <p>A long-running server with farms does not have an ore problem, it has a cobblestone problem.
 * Every dig produces far more rubbish than product, and the rubbish has to be walked somewhere and
 * thrown away. This lets a player name the rubbish once and never see it again.
 *
 * <p>The list is deliberately hard to change and easy to switch off. Adding a type asks for the
 * same command twice, because a voided block is gone in a way that nothing in this mod can undo;
 * turning the whole thing off takes one word and leaves the list where it is, so a player who
 * suddenly wants cobblestone does not have to rebuild their list afterwards.
 *
 * <p>What this does <em>not</em> touch is the skill. Mining a voided block pays exactly what
 * keeping it would pay, because the experience is worked out from the block that broke and has
 * never had anything to do with what fell out of it.
 */
public final class Tailings {
    /** The list, saved with the player file exactly as their levels are. */
    public static final Identifier ATTACHMENT_ID =
            // Still mcmmo_fabric after the rename to bcMMO: this string is in every save
            // file, and changing it would hide saved data rather than rename it.
            Identifier.fromNamespaceAndPath("mcmmo_fabric", "tailings");

    private static AttachmentType<Spoil> attachment;

    /**
     * When each player was last told that something was voided.
     *
     * <p>A cue on every block would be unbearable: the whole point of the perk is a long dig where
     * most of what breaks is spoil, so the sound has to say "this is working" now and then rather
     * than once a tick. Not saved, because it means nothing across a restart.
     */
    private static final Map<UUID, Long> LAST_CUE = new HashMap<>();

    /** A pending change waiting to be typed a second time, per player. */
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private final SkillRegistry registry;

    public Tailings(SkillRegistry registry) {
        this.registry = registry;
    }

    /**
     * One player's spoil list and whether it is switched on.
     *
     * <p>A record rather than a mutable object, so that saving it is the same act as changing it
     * and there is no way to change the list without the player file knowing.
     */
    public record Spoil(boolean on, List<String> blocks) {
        public static final Codec<Spoil> CODEC = RecordCodecBuilder.create(instance -> instance
                .group(
                        Codec.BOOL.optionalFieldOf("on", Boolean.FALSE).forGetter(Spoil::on),
                        Codec.STRING.listOf().optionalFieldOf("blocks", List.of())
                                .forGetter(Spoil::blocks))
                .apply(instance, Spoil::new));

        public static Spoil empty() {
            return new Spoil(false, List.of());
        }

        public Spoil withOn(boolean nowOn) {
            return new Spoil(nowOn, blocks);
        }

        public Spoil withBlocks(List<String> nowBlocks) {
            return new Spoil(on, List.copyOf(nowBlocks));
        }
    }

    /** What a player has asked for and not yet confirmed. */
    private record Pending(String what, long expiresAt) {
    }

    /** Called once at start-up, beside the other saved state. */
    public static void register() {
        attachment = AttachmentRegistry.create(ATTACHMENT_ID, builder -> builder
                .persistent(Spoil.CODEC)
                .copyOnDeath()
                .initializer(Spoil::empty));
    }

    private static AttachmentType<Spoil> attachment() {
        if (attachment == null) {
            throw new IllegalStateException("Tailings.register() has not run yet");
        }
        return attachment;
    }

    /** Forget every half-typed change and every cue clock, for when a world closes. */
    public static void clearAll() {
        LAST_CUE.clear();
        PENDING.clear();
    }

    public static Spoil listOf(ServerPlayer player) {
        return player.getAttachedOrCreate(attachment());
    }

    private static void store(ServerPlayer player, Spoil spoil) {
        player.setAttached(attachment(), spoil);
    }

    private Optional<Perk> perk() {
        return registry.get("mining").flatMap(skill -> skill.perk("tailings"));
    }

    /** How many types this player may name, which is the perk's own number. */
    public int allowance(ServerPlayer player) {
        SkillDefinition mining = registry.get("mining").orElse(null);
        if (mining == null) {
            return 0;
        }
        return (int) Math.round(Perks.value(player, mining, "tailings"));
    }

    /** True when the perk is unlocked for this player at all. */
    public boolean unlocked(ServerPlayer player) {
        SkillDefinition mining = registry.get("mining").orElse(null);
        Perk tailings = perk().orElse(null);
        if (mining == null || tailings == null) {
            return false;
        }
        return !tailings.isLocked(PlayerSkills.level(player, mining));
    }

    /** The level the perk waits for, for a message that has to name it. */
    public int unlockLevel() {
        return perk().map(p -> p.unlockedAt == null ? 0 : p.unlockedAt).orElse(0);
    }

    /** How long a change waits to be confirmed, named by the data. */
    private long confirmSeconds() {
        double seconds = perk().map(p -> p.extra("confirm_seconds", 15.0)).orElse(15.0);
        return (long) seconds;
    }

    /**
     * Whether this player's spoil list covers this block, and therefore whether it yields nothing.
     *
     * <p>Asked from inside the game's own drop code, on every block any player breaks, so it does
     * as little as it can: a switched-off list and a locked perk both answer before anything is
     * looked up.
     */
    public boolean voids(ServerPlayer player, BlockState state) {
        Spoil spoil = listOf(player);
        if (!spoil.on() || spoil.blocks().isEmpty() || !Perks.earns(player)) {
            return false;
        }
        if (!unlocked(player)) {
            return false;
        }

        Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id == null || !spoil.blocks().contains(id.toString())) {
            return false;
        }

        cue(player);
        return true;
    }

    /** A quiet confirmation that the list is working, at most once every cooldown. */
    private void cue(ServerPlayer player) {
        double ticks = perk().map(p -> p.extra("cooldown_ticks", 100.0)).orElse(100.0);
        long cooldown = (long) ticks;
        if (cooldown <= 0L || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        Long last = LAST_CUE.get(player.getUUID());
        if (last != null && now - last < cooldown) {
            return;
        }
        LAST_CUE.put(player.getUUID(), now);
        Feedback.voided(player);
    }

    // ---------------------------------------------------------------- the command's side

    /** What the player's list looks like right now, as lines for chat. */
    public List<String> describe(ServerPlayer player) {
        List<String> lines = new ArrayList<>();
        if (!unlocked(player)) {
            lines.add("Tailings is locked until Mining level " + unlockLevel() + ".");
            return lines;
        }
        Spoil spoil = listOf(player);
        lines.add(spoil.on()
                ? "Tailings is ON. These block types yield nothing when you mine them:"
                : "Tailings is off. These block types are listed but nothing is being voided:");
        if (spoil.blocks().isEmpty()) {
            lines.add("  (nothing listed)");
        } else {
            for (String block : spoil.blocks()) {
                lines.add("  " + block);
            }
        }
        lines.add("  " + spoil.blocks().size() + " of " + allowance(player) + " used.");
        return lines;
    }

    /**
     * Switches the list on or off.
     *
     * @return the lines to tell the player
     */
    public List<String> setOn(ServerPlayer player, boolean on) {
        if (!unlocked(player)) {
            return List.of("Tailings is locked until Mining level " + unlockLevel() + ".");
        }
        Spoil spoil = listOf(player);
        if (on && !spoil.blocks().isEmpty() && !confirmed(player, "on")) {
            List<String> lines = new ArrayList<>();
            lines.add("This will start destroying " + spoil.blocks().size()
                    + " block type" + (spoil.blocks().size() == 1 ? "" : "s") + " as you mine:");
            for (String block : spoil.blocks()) {
                lines.add("  " + block);
            }
            lines.add("Type /skills tailings on again within " + confirmSeconds()
                    + " seconds to confirm.");
            return lines;
        }
        store(player, spoil.withOn(on));
        Feedback.tailingsSwitched(player, on);
        return List.of(on
                ? "Tailings on. Listed blocks now yield nothing."
                : "Tailings off. Everything drops normally again; your list is kept.");
    }

    /**
     * Adds a block type, once the player has asked for it twice.
     *
     * <p>This is the only operation here that destroys anything, so it is the only one that both
     * names what will be lost and insists on being repeated.
     */
    public List<String> add(ServerPlayer player, String typed) {
        if (!unlocked(player)) {
            return List.of("Tailings is locked until Mining level " + unlockLevel() + ".");
        }

        Identifier id = parse(typed);
        if (id == null) {
            return List.of("No block called '" + typed + "'.");
        }

        Spoil spoil = listOf(player);
        String name = id.toString();
        if (spoil.blocks().contains(name)) {
            return List.of(name + " is already on your list.");
        }
        int allowed = allowance(player);
        if (spoil.blocks().size() >= allowed) {
            return List.of("Your list is full at " + allowed
                    + ". Remove one with /skills tailings remove <block>.");
        }
        if (!confirmed(player, "add " + name)) {
            return List.of(
                    "This will permanently destroy every " + name + " you mine, with no drop and"
                            + " no way to get it back.",
                    "Type /skills tailings add " + name + " again within " + confirmSeconds()
                            + " seconds to confirm.");
        }

        List<String> blocks = new ArrayList<>(spoil.blocks());
        blocks.add(name);
        store(player, spoil.withBlocks(blocks));
        Feedback.tailingsEdited(player);
        return List.of(name + " added. " + blocks.size() + " of " + allowed + " used."
                + (spoil.on() ? "" : " Tailings is still off; /skills tailings on starts it."));
    }

    /** Takes a block type off the list. Safe, so it asks for nothing. */
    public List<String> remove(ServerPlayer player, String typed) {
        Identifier id = parse(typed);
        if (id == null) {
            return List.of("No block called '" + typed + "'.");
        }
        Spoil spoil = listOf(player);
        String name = id.toString();
        if (!spoil.blocks().contains(name)) {
            return List.of(name + " is not on your list.");
        }
        List<String> blocks = new ArrayList<>(spoil.blocks());
        blocks.remove(name);
        store(player, spoil.withBlocks(blocks));
        Feedback.tailingsEdited(player);
        return List.of(name + " removed. " + blocks.size() + " of " + allowance(player) + " used.");
    }

    /** Empties the list. Also safe: it only ever stops things being destroyed. */
    public List<String> clear(ServerPlayer player) {
        Spoil spoil = listOf(player);
        if (spoil.blocks().isEmpty()) {
            return List.of("Your list is already empty.");
        }
        store(player, spoil.withBlocks(List.of()));
        Feedback.tailingsEdited(player);
        return List.of("List cleared. Nothing is being voided.");
    }

    /**
     * Whether this exact request has been made once already and is still waiting.
     *
     * <p>Recording the request as text rather than as a flag is what stops one confirmation being
     * spent on a different change: asking to add gravel and then asking to add diamond ore is two
     * different strings, so the second one asks again.
     */
    private boolean confirmed(ServerPlayer player, String what) {
        long now = System.currentTimeMillis();
        Pending pending = PENDING.get(player.getUUID());
        if (pending != null && pending.what().equals(what) && now < pending.expiresAt()) {
            PENDING.remove(player.getUUID());
            return true;
        }
        PENDING.put(player.getUUID(),
                new Pending(what, now + confirmSeconds() * 1000L));
        return false;
    }

    /** Forget a player's half-typed change when they leave. */
    public static void forget(UUID player) {
        PENDING.remove(player);
        LAST_CUE.remove(player);
    }

    /**
     * The block a player typed, accepting a bare name as a vanilla one.
     *
     * <p>Typing {@code cobblestone} is what a player will actually do, and writing
     * {@code minecraft:} in front of everything is a tax on them rather than on the mod.
     */
    private static Identifier parse(String typed) {
        String cleaned = typed.trim().toLowerCase(Locale.ROOT);
        if (cleaned.isEmpty()) {
            return null;
        }
        if (!cleaned.contains(":")) {
            cleaned = "minecraft:" + cleaned;
        }
        Identifier id = Identifier.tryParse(cleaned);
        if (id == null) {
            return null;
        }
        return BuiltInRegistries.BLOCK.get(id).isPresent() ? id : null;
    }

    /** Every block name, for tab completion. The caller decides how many to offer. */
    public static Iterable<Identifier> everyBlock() {
        return BuiltInRegistries.BLOCK.keySet();
    }
}
