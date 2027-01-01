package dev.badger.bcmmo.perk;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The mark a crafted piece carries, and the promise it represents.
 *
 * <p>Smithing's three Forging perks used to put their enchantment on the piece the moment it left
 * the crafting grid, at level one. That was the wrong shape twice over. It handed out an
 * enchantment nobody asked for, and level one of anything is worth almost nothing, so the reward
 * for six hundred levels of smithing was an Unbreaking I pickaxe. The design note in
 * {@code smithing.json} said from the start what it should have been instead: the bonus must be
 * <em>stored apart from the enchantment and reapplied</em>, because the anvil clamps every
 * enchantment to its natural maximum and a bonus written into the enchantment itself is thrown
 * away the first time the piece is repaired.
 *
 * <p>So a crafted piece now carries a mark rather than an enchantment: a list of the enchantments
 * that will land one level higher than they should, <em>when they are eventually put on</em>. An
 * Efficiency V pickaxe comes out of the table at VI. The mark costs nothing until it is redeemed,
 * and it survives the anvil because it is not an enchantment.
 *
 * <p>Two lists are kept, both inside the item's own custom data:
 *
 * <ul>
 *   <li><b>grants</b> — which enchantments this piece was forged for. Written once, at craft.</li>
 *   <li><b>used</b> — which of them have already been redeemed. Without this the bonus would be
 *       paid again on every anvil operation, and an Efficiency VI pickaxe repaired five times
 *       would come out at XI.</li>
 * </ul>
 *
 * <p>Both are stored as compounds keyed by the enchantment's name rather than as lists, because a
 * set is what they are and a compound cannot hold the same key twice. The player sees the mark as
 * lore, which a vanilla client renders unaided — this is a server-side mod and nothing may depend
 * on the client knowing anything.
 */
public final class Forged {

    /** Our own corner of the item's custom data. Never reuse a vanilla key. */
    public static final String ROOT = "bcmmo_forged";

    private static final String GRANTS = "grants";
    private static final String USED = "used";
    private static final String MASTERED = "mastered";
    private static final String PENDING = "mastery_pending";

    private Forged() {
    }

    /**
     * Marks a freshly crafted piece as forged for these enchantments, and says so in its lore.
     *
     * <p>Does nothing when the list is empty, so an unqualified piece is not given an empty mark
     * that would show up as a blank line in its tooltip.
     */
    public static void mark(ItemStack stack, List<String> enchantmentIds) {
        if (stack.isEmpty() || enchantmentIds.isEmpty()) {
            return;
        }
        // Only what is not already marked. This runs every time a crafting grid rebuilds its
        // result, which is on every slot change, so marking twice has to be harmless: without
        // this the lore would gain a duplicate line on every keystroke in the grid.
        Set<String> already = grants(stack);
        Set<String> wanted = new LinkedHashSet<>();
        for (String id : enchantmentIds) {
            if (!already.contains(id)) {
                wanted.add(id);
            }
        }
        if (wanted.isEmpty()) {
            return;
        }

        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            CompoundTag mine = root.getCompoundOrEmpty(ROOT);
            CompoundTag grants = mine.getCompoundOrEmpty(GRANTS);
            for (String id : wanted) {
                grants.putBoolean(id, true);
            }
            mine.put(GRANTS, grants);
            root.put(ROOT, mine);
        });

        ItemLore lore = stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        Set<String> lines = new LinkedHashSet<>();
        for (Component line : lore.lines()) {
            lines.add(line.getString());
        }
        for (String id : wanted) {
            if (lines.contains(promise(id)) || lines.contains(spent(id))) {
                continue;
            }
            lore = lore.withLineAdded(
                    Component.literal(promise(id)).withStyle(ChatFormatting.AQUA));
        }
        stack.set(DataComponents.LORE, lore);

        // A forged piece leaves the grid with no enchantment, so without this it looks exactly
        // like an ordinary one at a glance - the lore is the only difference and a player has to
        // hover to see it. The glint says "this is not an ordinary pickaxe" across the room.
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);

        // Rarity only tints the name the item already has; it does not rename anything, which is
        // what was asked for. RARE is the game's aqua, matching the lore lines above, and every
        // ordinary tool is COMMON, so a forged piece is distinguishable in a full chest.
        stack.set(DataComponents.RARITY, Rarity.RARE);
    }

    /**
     * Marks a piece as owing a Forging Mastery coin toss, and says so in its lore.
     *
     * <p><b>The toss itself is deliberately not made here.</b> This runs while the piece is still
     * sitting in the crafting grid, where the player can see it and has not committed to it, so a
     * decided outcome would be an invitation: take the ingredients out, put them back, and look
     * again until Silk Touch II comes up. That is a free re-roll against a perk whose whole point
     * is that it is a coin toss, and it was reported from play as exactly that.
     *
     * <p>So the grid shows the odds and nothing else. The toss is made in
     * {@link #takeMastery} once the piece has actually been crafted and is in the
     * player\'s hands, by which point there is nothing left to cycle.
     */
    public static void promiseMastery(ItemStack stack, String chance) {
        if (stack.isEmpty() || mastered(stack) || owesMastery(stack)) {
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            CompoundTag mine = root.getCompoundOrEmpty(ROOT);
            mine.putBoolean(PENDING, true);
            root.put(ROOT, mine);
        });
        ItemLore lore = stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        for (Component line : lore.lines()) {
            if (line.getString().equals(chance)) {
                return;
            }
        }
        stack.set(DataComponents.LORE,
                lore.withLineAdded(Component.literal(chance).withStyle(ChatFormatting.AQUA)));
    }

    /** Whether this piece is still owed its Mastery toss. */
    public static boolean owesMastery(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null
                && data.copyTag().getCompoundOrEmpty(ROOT).getBooleanOr(PENDING, false);
    }

    /**
     * Clears the owed toss and takes the promise line back off the lore.
     *
     * <p>Called once the toss has been made, win or lose. The line has to go either way: a piece
     * that still advertises a fifty per cent chance after the chance has been taken is telling its
     * owner something untrue, and on a loss there is nothing else to show them.
     */
    public static void takeMastery(ItemStack stack, String chance) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            CompoundTag mine = root.getCompoundOrEmpty(ROOT);
            mine.putBoolean(PENDING, false);
            mine.putBoolean(MASTERED, true);
            root.put(ROOT, mine);
        });
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) {
            return;
        }
        List<Component> kept = new ArrayList<>();
        boolean dropped = false;
        for (Component line : lore.lines()) {
            if (!dropped && chance.equals(line.getString())) {
                dropped = true;
                continue;
            }
            kept.add(line);
        }
        if (dropped) {
            stack.set(DataComponents.LORE, new ItemLore(kept));
        }
    }

    /**
     * Whether Forging Mastery has already had its say on this result.
     *
     * <p>Needed for the same reason the grants list is checked before adding to it: marking runs
     * every time a crafting grid rebuilds its result, and Mastery's enchantment must not be
     * applied twice to the same piece.
     */
    public static boolean mastered(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null
                && data.copyTag().getCompoundOrEmpty(ROOT).getBooleanOr(MASTERED, false);
    }

    /** The enchantments this piece was forged for, by name. Empty for anything not forged. */
    public static Set<String> grants(ItemStack stack) {
        return keysOf(stack, GRANTS);
    }

    /** The ones already redeemed, so the bonus is never paid twice. */
    public static Set<String> used(ItemStack stack) {
        return keysOf(stack, USED);
    }

    /** Whether this piece carries any forging mark at all — the cheap early exit. */
    public static boolean any(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getCompoundOrEmpty(ROOT).contains(GRANTS);
    }

    /** The lore line an unredeemed mark shows. */
    static String promise(String enchantmentId) {
        return "Forged: " + readable(enchantmentId) + " +1";
    }

    /** What that line becomes once the bonus has been paid. */
    private static String spent(String enchantmentId) {
        return "Forged: " + readable(enchantmentId) + " +1 (applied)";
    }

    /**
     * Records that this enchantment's bonus has now been paid, and says so on the item.
     *
     * <p>The lore line is rewritten rather than left, because a piece that still reads
     * "Forged: Efficiency +1" after the bonus has been spent is telling its owner something untrue,
     * and they would reasonably expect a second level from the next book. Only the exact line this
     * class wrote is replaced, matched on its text, so anything else in the lore - a name a player
     * gave it, a line from another mod - is left alone.
     */
    public static void markUsed(ItemStack stack, String enchantmentId) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            CompoundTag mine = root.getCompoundOrEmpty(ROOT);
            CompoundTag used = mine.getCompoundOrEmpty(USED);
            used.putBoolean(enchantmentId, true);
            mine.put(USED, used);
            root.put(ROOT, mine);
        });

        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) {
            return;
        }
        String was = promise(enchantmentId);
        List<Component> lines = new ArrayList<>();
        boolean changed = false;
        for (Component line : lore.lines()) {
            if (!changed && was.equals(line.getString())) {
                lines.add(Component.literal(spent(enchantmentId))
                        .withStyle(ChatFormatting.DARK_GRAY));
                changed = true;
            } else {
                lines.add(line);
            }
        }
        if (changed) {
            stack.set(DataComponents.LORE, new ItemLore(lines));
        }
    }

    /**
     * Whether this mark covers that enchantment and has not yet paid out for it.
     *
     * <p>Takes the holder rather than a name so the caller never has to touch a registry: a holder
     * can answer whether it is a given identifier by itself.
     */
    public static String owed(ItemStack stack, Holder<Enchantment> enchantment) {
        if (!any(stack)) {
            return null;
        }
        Set<String> used = used(stack);
        for (String id : grants(stack)) {
            if (used.contains(id)) {
                continue;
            }
            Identifier parsed = Identifier.tryParse(id);
            if (parsed != null && enchantment.is(parsed)) {
                return id;
            }
        }
        return null;
    }

    private static Set<String> keysOf(ItemStack stack, String which) {
        if (stack.isEmpty()) {
            return Set.of();
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return Set.of();
        }
        CompoundTag held = data.copyTag().getCompoundOrEmpty(ROOT).getCompoundOrEmpty(which);
        return new LinkedHashSet<>(held.keySet());
    }

    /** "minecraft:efficiency" as a player would read it: "Efficiency". */
    static String readable(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        List<String> words = new ArrayList<>();
        for (String part : path.split("_")) {
            if (part.isEmpty()) {
                continue;
            }
            words.add(part.substring(0, 1).toUpperCase(Locale.ROOT) + part.substring(1));
        }
        return words.isEmpty() ? path : String.join(" ", words);
    }
}
