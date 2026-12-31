package dev.badger.mcmmo.perk;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Optional;

/**
 * Looking an enchantment up by the name the data gives it.
 *
 * <p>Enchantments are not a fixed list in this version: they come from the world's own registry,
 * which a data pack can add to. So a mod that wants one has to ask the world for it rather than
 * naming a constant, and a world that has never heard of the name must leave the mod doing
 * nothing rather than failing.
 */
public final class Enchantments {
    private Enchantments() {
    }

    /** The enchantment this world knows by that name, or null when it knows none. */
    public static Holder<Enchantment> holder(ServerPlayer player, String name) {
        Identifier id = Identifier.tryParse(name);
        if (id == null) {
            return null;
        }
        Registry<Enchantment> all = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Optional<Holder.Reference<Enchantment>> found = all.get(id);
        return found.<Holder<Enchantment>>map(reference -> reference).orElse(null);
    }

    /** What level of that enchantment this piece carries, or zero. */
    public static int levelOn(ServerPlayer player, ItemStack stack, String name) {
        Holder<Enchantment> enchantment = holder(player, name);
        if (enchantment == null || stack.isEmpty()) {
            return 0;
        }
        return EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
    }

    /** Puts a level of that enchantment on the piece, replacing whatever was there. */
    public static boolean setOn(ServerPlayer player, ItemStack stack, String name, int level) {
        Holder<Enchantment> enchantment = holder(player, name);
        if (enchantment == null || stack.isEmpty() || level <= 0) {
            return false;
        }
        EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(enchantment, level));
        return true;
    }

    /** Raises that enchantment on the piece by this many levels, from whatever it had. */
    public static boolean addOn(ServerPlayer player, ItemStack stack, String name, int levels) {
        Holder<Enchantment> enchantment = holder(player, name);
        if (enchantment == null || stack.isEmpty() || levels <= 0) {
            return false;
        }
        EnchantmentHelper.updateEnchantments(stack, mutable ->
                mutable.set(enchantment, mutable.getLevel(enchantment) + levels));
        return true;
    }
}
