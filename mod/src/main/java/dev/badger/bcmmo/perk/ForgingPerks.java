package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.player.PlayerSkills;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Smithing's crafting perks: a piece leaves the grid already better than the game allows.
 *
 * <p>The point is an incentive to craft rather than to trade or to loot. A villager sells good
 * gear and a chest holds better, and on a server with everything stockpiled a crafting table is
 * the one place nobody has a reason to stand. These perks give it one: a crafted tool carries a
 * level the game will not otherwise hand out, so the best pickaxe in the world is one you made.
 *
 * <p>Four perks here, in order of level.
 *
 * <ul>
 *   <li><b>Unbreaking</b> at 100, on anything that wears out.</li>
 *   <li><b>Efficiency</b> at 400, on a digging tool. This is the one with teeth: breaking stone in
 *       a single tick needs a mining speed of 45, a diamond pickaxe at Efficiency V reaches 34 and
 *       netherite 35, and at Efficiency VI diamond reaches exactly 45. One level is the whole
 *       difference between a crafted pickaxe and a traded one.</li>
 *   <li><b>Protection</b> at 800, on armour.</li>
 *   <li><b>Mastery</b> at 1000: half of crafted digging tools get Silk Touch II or Fortune V, by a
 *       coin toss. The game treats those two as mutually exclusive, so a tool is one or the other
 *       for life.</li>
 * </ul>
 *
 * <p>Also here, because it is smithing and reached the same way: <b>Understanding the Art</b>,
 * extra vanilla experience for every item taken out of a furnace.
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

        boolean any = false;
        any |= apply(crafter, smithing, level, made, "forging_unbreaking",
                made.isDamageableItem());
        any |= apply(crafter, smithing, level, made, "forging_efficiency", digger);
        any |= apply(crafter, smithing, level, made, "forging_protection",
                endsWithAny(item, ARMOUR));
        any |= mastery(crafter, smithing, level, made, digger);

        if (any) {
            Feedback.forged(crafter);
        }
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
    private boolean mastery(ServerPlayer crafter, SkillDefinition smithing, double level,
                            ItemStack made, boolean digger) {
        if (!digger) {
            return false;
        }
        Perk perk = smithing.perk("forging_mastery").orElse(null);
        if (perk == null || perk.isLocked(level)) {
            return false;
        }
        double chance = Perks.value(crafter, smithing, "forging_mastery");
        if (Perks.times(chance, false, crafter.getRandom()) <= 0) {
            PerkLog.note(crafter, "Forging Mastery " + PerkLog.chance(chance) + " no");
            return false;
        }

        boolean silk = crafter.getRandom().nextBoolean();
        String which = silk ? SILK_TOUCH : FORTUNE;
        int want = (int) perk.extra(silk ? "silk_touch_level" : "fortune_level", 0.0);
        if (want <= 0 || !Enchantments.setOn(crafter, made, which, want)) {
            return false;
        }

        PerkLog.note(crafter, "Forging Mastery " + PerkLog.chance(chance) + " gave "
                + which + " " + want);
        Feedback.mastered(crafter);
        return true;
    }

    /**
     * Puts one perk's enchantment on the piece, if the perk is unlocked and the piece qualifies.
     *
     * @return whether anything was actually changed
     */
    private boolean apply(ServerPlayer crafter, SkillDefinition smithing, double level,
                          ItemStack made, String perkId, boolean qualifies) {
        if (!qualifies) {
            return false;
        }
        Perk perk = smithing.perk(perkId).orElse(null);
        if (perk == null || perk.isLocked(level)) {
            return false;
        }

        String name = perk.textOf("enchantment", "");
        int bonus = (int) perk.extra("enchantment_levels", 1.0);
        if (name.isEmpty() || bonus <= 0) {
            return false;
        }
        if (!Enchantments.addOn(crafter, made, name, bonus)) {
            return false;
        }

        PerkLog.note(crafter, perk.name + " put " + bonus + " level(s) of " + name
                + " on the " + BuiltInRegistries.ITEM.getKey(made.getItem()).getPath());
        return true;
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
