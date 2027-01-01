package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.player.PlayerSkills;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Smithing's crafting perks: a piece leaves the grid already better than the game allows.
 *
 * <p>The point is an incentive to craft rather than to trade or to loot. A villager sells good
 * gear and a chest holds better, and on a server with everything stockpiled a crafting table is
 * the one place nobody has a reason to stand. These perks give it one: a crafted tool carries a
 * level the game will not otherwise hand out, so the best pickaxe in the world is one you made.
 *
 * <p><b>Three of the four do not enchant anything.</b> They used to, at level one, the moment the
 * piece left the grid, and that was wrong twice over: it handed out an enchantment nobody chose,
 * and level one of anything is nearly worthless, so six hundred levels of smithing bought an
 * Unbreaking I pickaxe. Worse, the anvil clamps every enchantment to its natural maximum, so a
 * bonus written into the enchantment was thrown away the first time the piece was repaired. The
 * design note in the data said so from the start and the code had never done it.
 *
 * <p>They now leave a <em>mark</em> instead, and the mark is redeemed later, when the player
 * actually enchants the piece — see {@link Forged} for the mark and {@link ForgingBonus} for the
 * payout. An Efficiency V pickaxe comes out of the table at VI, which is the level that matters.
 *
 * <ul>
 *   <li><b>Unbreaking</b>, on anything that wears out.</li>
 *   <li><b>Efficiency</b>, on a digging tool. This is the one with teeth: breaking stone in a
 *       single tick needs a mining speed of 45, a diamond pickaxe at Efficiency V reaches 34 and
 *       netherite 35, and at Efficiency VI diamond reaches exactly 45. One level is the whole
 *       difference between a crafted pickaxe and a traded one, and it is why the bonus waits for
 *       the enchantment rather than arriving with the item.</li>
 *   <li><b>Protection</b>, on armour.</li>
 *   <li><b>Mastery</b>, the exception: it does enchant on craft, because Silk Touch II and
 *       Fortune V are whole levels past the maximum rather than one step up from whatever a player
 *       manages, and there is nothing to wait for. Half of crafted digging tools get one or the
 *       other, by a coin toss; the game treats the two as mutually exclusive, so a tool is one or
 *       the other for life.</li>
 * </ul>
 *
 * <p>Every perk names its own enchantment and its own figures in the data. What each one applies
 * to is the only thing decided in this class, because "a tool", "armour" and "anything that wears
 * out" are categories rather than numbers.
 */
public final class ForgingPerks {

    private static final String SILK_TOUCH = "minecraft:silk_touch";
    private static final String FORTUNE = "minecraft:fortune";

    /** Suffixes of the things Efficiency, and Mastery, belong on. */
    private static final List<String> DIGGERS =
            List.of("_pickaxe", "_axe", "_shovel", "_hoe");

    /** Suffixes of the things Protection belongs on. */
    private static final List<String> ARMOUR =
            List.of("_helmet", "_chestplate", "_leggings", "_boots");

    private final SkillRegistry registry;

    public ForgingPerks(SkillRegistry registry) {
        this.registry = registry;
    }

    /**
     * A piece has just been taken out of a crafting grid.
     *
     * <p>Called from inside the game's own code, so it must never throw and never assume. A stack
     * that qualifies for nothing leaves unchanged.
     */
    public void crafted(ServerPlayer crafter, ItemStack made) {
        if (made.isEmpty() || !Perks.earns(crafter)) {
            return;
        }

        SkillDefinition smithing = registry.get("smithing").orElse(null);
        if (smithing == null) {
            return;
        }
        double level = PlayerSkills.level(crafter, smithing);
        String item = BuiltInRegistries.ITEM.getKey(made.getItem()).getPath();
        boolean digger = endsWithAny(item, DIGGERS);

        List<String> marks = new ArrayList<>();
        collect(marks, smithing, level, "forging_unbreaking", made.isDamageableItem());
        collect(marks, smithing, level, "forging_efficiency", digger);
        collect(marks, smithing, level, "forging_protection", endsWithAny(item, ARMOUR));

        if (!marks.isEmpty()) {
            Forged.mark(made, marks);
        }
        mastery(crafter, smithing, level, made, digger);
    }

    /**
     * The result has actually been taken, so say so and let the next craft roll again.
     *
     * <p>Split from the marking above because the two have to happen at different moments, and
     * finding that out cost a real bug. Shift-clicking a crafting result moves the item into the
     * inventory <em>first</em> and only then tells anybody it was crafted, handing the mod a stack
     * that has already been emptied - so a mark applied at that point went onto a husk and the
     * player walked away with an unmarked tool. Everything that edits the item therefore happens
     * while it is still sitting in the result slot; everything that only announces or resets
     * happens here, where an emptied stack does not matter.
     */
    public void craftTaken(ServerPlayer crafter, ItemStack taken) {
        if (!Perks.earns(crafter)) {
            return;
        }
        if (Forged.any(taken)) {
            Feedback.forged(crafter);
        }
        resolveMastery(crafter);
    }

    /**
     * Items have just been taken out of a furnace: Understanding the Art.
     *
     * <p>Taken out rather than finished, because a furnace emptying into a hopper belongs to the
     * hopper and there would be nobody to pay.
     */
    public void smelted(ServerPlayer smith, int howMany) {
        if (howMany <= 0 || !Perks.earns(smith)) {
            return;
        }
        SkillDefinition smithing = registry.get("smithing").orElse(null);
        if (smithing == null) {
            return;
        }
        Perk perk = smithing.perk("understanding_the_art").orElse(null);
        if (perk == null || perk.isLocked(PlayerSkills.level(smith, smithing))) {
            return;
        }
        double perItem = Perks.value(smith, smithing, "understanding_the_art");
        int points = (int) Math.round(perItem * howMany);
        if (points <= 0) {
            return;
        }

        PerkLog.note(smith, "Understanding the Art gave " + points + " experience");
        Feedback.wellSmelted(smith);
        smith.giveExperiencePoints(points);
    }

    /**
     * Forging Mastery: a coin toss between Silk Touch II and Fortune V, half the time.
     *
     * <p>Both are one level past what the game will give, and both are named in the data. The coin
     * toss is deliberate: a certainty would make every crafted pickaxe the best pickaxe, and it is
     * the toss that makes a good one worth keeping.
     */
    private void mastery(ServerPlayer crafter, SkillDefinition smithing, double level,
                         ItemStack made, boolean digger) {
        if (!digger) {
            return;
        }
        Perk perk = smithing.perk("forging_mastery").orElse(null);
        if (perk == null || perk.isLocked(level)) {
            return;
        }
        // Promise only. Nothing is decided while the piece is in the grid, where the player can
        // look at it and put the ingredients back; see Forged.promiseMastery for why.
        Forged.promiseMastery(made, masteryPromise(crafter, smithing));
    }

    /** The lore line that states the odds, worded once so the promise and its removal match. */
    private String masteryPromise(ServerPlayer crafter, SkillDefinition smithing) {
        double chance = Perks.value(crafter, smithing, "forging_mastery");
        Perk perk = smithing.perk("forging_mastery").orElse(null);
        int silk = perk == null ? 0 : (int) perk.extra("silk_touch_level", 0.0);
        int fortune = perk == null ? 0 : (int) perk.extra("fortune_level", 0.0);
        return String.format(Locale.ROOT, "Forging Mastery: %s chance of %s or %s, decided on craft",
                PerkLog.chance(chance),
                Forged.readable(SILK_TOUCH) + " " + roman(silk),
                Forged.readable(FORTUNE) + " " + roman(fortune));
    }

    /**
     * Makes the Mastery toss, now that the piece has really been crafted.
     *
     * <p>Looks for the promise on the stacks the player now holds rather than on the stack handed
     * to the take, because a shift-click has already emptied that one into the inventory. Every
     * piece is tossed for separately, which is also more correct than the old arrangement:
     * shift-crafting five pickaxes is five coin tosses, not one answer copied five times.
     */
    private void resolveMastery(ServerPlayer crafter) {
        SkillDefinition smithing = registry.get("smithing").orElse(null);
        if (smithing == null) {
            return;
        }
        double level = PlayerSkills.level(crafter, smithing);
        Perk perk = smithing.perk("forging_mastery").orElse(null);
        if (perk == null || perk.isLocked(level)) {
            return;
        }
        String promise = masteryPromise(crafter, smithing);
        double chance = Perks.value(crafter, smithing, "forging_mastery");

        boolean anyWon = false;
        boolean anyDecided = false;
        for (ItemStack held : heldStacks(crafter)) {
            if (!Forged.owesMastery(held)) {
                continue;
            }
            anyDecided = true;
            Forged.takeMastery(held, promise);

            if (Perks.times(chance, false, crafter.getRandom()) <= 0) {
                PerkLog.note(crafter, "Forging Mastery " + PerkLog.chance(chance) + " no");
                continue;
            }
            boolean silk = crafter.getRandom().nextBoolean();
            String which = silk ? SILK_TOUCH : FORTUNE;
            int want = (int) perk.extra(silk ? "silk_touch_level" : "fortune_level", 0.0);
            if (want <= 0 || !Enchantments.setOn(crafter, held, which, want)) {
                continue;
            }
            PerkLog.note(crafter, "Forging Mastery " + PerkLog.chance(chance) + " gave "
                    + which + " " + want);
            anyWon = true;
        }

        if (anyWon) {
            Feedback.mastered(crafter);
        }
        if (anyDecided) {
            crafter.containerMenu.broadcastChanges();
        }
    }

    /** Everything the player is holding that a freshly crafted piece could be sitting in. */
    private static List<ItemStack> heldStacks(ServerPlayer crafter) {
        List<ItemStack> all = new ArrayList<>();
        Inventory inventory = crafter.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) {
                all.add(stack);
            }
        }
        if (crafter.containerMenu != null) {
            ItemStack carried = crafter.containerMenu.getCarried();
            if (!carried.isEmpty()) {
                all.add(carried);
            }
        }
        return all;
    }

    /** Small roman numerals, for the two levels the promise names. */
    private static String roman(int value) {
        return switch (value) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            default -> String.valueOf(value);
        };
    }

    /**
     * Adds one perk's enchantment to the list this piece will be marked for.
     *
     * <p>Nothing is written to the piece here and no enchantment is applied: the mark is the
     * promise, and the player redeems it by enchanting. A perk that is locked, absent, or names no
     * enchantment simply adds nothing.
     */
    private void collect(List<String> marks, SkillDefinition smithing, double level,
                         String perkId, boolean qualifies) {
        if (!qualifies) {
            return;
        }
        Perk perk = smithing.perk(perkId).orElse(null);
        if (perk == null || perk.isLocked(level)) {
            return;
        }

        String name = perk.textOf("enchantment", "");
        int bonus = (int) perk.extra("enchantment_levels", 1.0);
        if (name.isEmpty() || bonus <= 0 || marks.contains(name)) {
            return;
        }
        marks.add(name);
    }

    private static boolean endsWithAny(String item, List<String> suffixes) {
        for (String suffix : suffixes) {
            if (item.endsWith(suffix)) {
                return true;
            }
        }
        return false;
    }
}
