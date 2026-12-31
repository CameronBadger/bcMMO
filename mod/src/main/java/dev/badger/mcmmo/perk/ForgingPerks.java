package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.List;
import java.util.Optional;

/**
 * Smithing's three Forging perks: a crafted piece leaves the grid already enchanted.
 *
 * <p>The point is an incentive to craft rather than to trade or to loot. A villager sells good
 * gear and a chest holds better, and on a server with everything stockpiled a crafting table is
 * the one place nobody has a reason to stand. These perks give it one: a crafted tool carries a
 * level the game will not otherwise allow, so the best pickaxe in the world is one you made.
 *
 * <p>Efficiency is the one that matters. Breaking stone in a single tick needs a mining speed of
 * 45. A diamond pickaxe at Efficiency V reaches 34 and netherite 35, so neither gets there; at
 * Efficiency VI diamond reaches exactly 45 and netherite 46. That one level is the whole
 * difference between a crafted pickaxe and a traded one.
 *
 * <p>Each perk names its own enchantment in the data, so the figures and the names are the skill
 * file's rather than this class's. What each applies to is the only thing decided here, because
 * "a tool", "armour" and "anything that wears out" are categories rather than numbers.
 */
public final class ForgingPerks {

    /** Suffixes of the things Efficiency belongs on. */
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
     * that qualifies for nothing simply leaves unchanged.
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

        boolean any = false;
        any |= apply(crafter, smithing, level, made, "forging_unbreaking",
                made.isDamageableItem());
        any |= apply(crafter, smithing, level, made, "forging_efficiency",
                endsWithAny(item, DIGGERS));
        any |= apply(crafter, smithing, level, made, "forging_protection",
                endsWithAny(item, ARMOUR));

        if (any) {
            Feedback.forged(crafter);
        }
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

        Holder<Enchantment> enchantment = find(crafter, name);
        if (enchantment == null) {
            return false;
        }

        EnchantmentHelper.updateEnchantments(made, mutable ->
                mutable.set(enchantment, mutable.getLevel(enchantment) + bonus));
        PerkLog.note(crafter, perk.name + " put " + bonus + " level(s) of "
                + name + " on the " + BuiltInRegistries.ITEM.getKey(made.getItem()).getPath());
        return true;
    }

    /** The enchantment the data names, or null when this world does not have one by that name. */
    private Holder<Enchantment> find(ServerPlayer crafter, String name) {
        Identifier id = Identifier.tryParse(name);
        if (id == null) {
            return null;
        }
        Registry<Enchantment> all = crafter.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Optional<Holder.Reference<Enchantment>> found = all.get(id);
        return found.<Holder<Enchantment>>map(reference -> reference).orElse(null);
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
