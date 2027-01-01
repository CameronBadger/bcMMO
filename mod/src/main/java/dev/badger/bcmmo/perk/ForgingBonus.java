package dev.badger.bcmmo.perk;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Paying out a forging mark: the moment an enchantment lands on a forged piece, it lands higher.
 *
 * <p>This runs from inside the game's own enchantment-writing code, which is the only place that
 * sees every way an enchantment can arrive. There are two such places and they do not share a
 * path: the enchanting table goes through {@code ItemStack.enchant}, which calls
 * {@code EnchantmentHelper.updateEnchantments}, while the anvil bypasses that entirely and calls
 * {@code EnchantmentHelper.setEnchantments} with a finished list. Hooking one would silently miss
 * the other, and the anvil is the more likely of the two for a book.
 *
 * <p>Paying out is recorded on the item, not inferred. Without that record the bonus would be paid
 * again every time the anvil recomputed its output — and the anvil recomputes on every click — so
 * a forged pickaxe would climb a level each time its owner opened an anvil. With the record, the
 * bonus is paid exactly once per enchantment per piece, whenever it happens to be redeemed.
 *
 * <p>Two guards matter here and neither is optional.
 *
 * <ul>
 *   <li><b>Re-entry.</b> Writing the raised level is itself an enchantment write, which would call
 *       this again. The flag below stops that, and it is a thread local because the server thread
 *       is not the only thread that can touch an item stack.</li>
 *   <li><b>One level, once.</b> The bonus is a single level on top of whatever arrived, and never
 *       more than one past the enchantment's own maximum. Efficiency V becomes VI and stops;
 *       Efficiency VI from any other source is left exactly as it is, never lowered.</li>
 * </ul>
 */
public final class ForgingBonus {

    /** True while this class is the one doing the writing, so it does not answer its own call. */
    private static final ThreadLocal<Boolean> PAYING = ThreadLocal.withInitial(() -> false);

    private ForgingBonus() {
    }

    /**
     * Raises any enchantment this piece was forged for and has not yet been paid for.
     *
     * <p>Called from a mixin, so it must never throw: a piece that is not forged, or that carries
     * nothing it was forged for, leaves untouched.
     */
    public static void redeem(ItemStack stack) {
        if (PAYING.get() || stack == null || stack.isEmpty() || !Forged.any(stack)) {
            return;
        }
        ItemEnchantments present = stack.get(DataComponents.ENCHANTMENTS);
        if (present == null || present.isEmpty()) {
            return;
        }

        PAYING.set(true);
        try {
            for (Holder<Enchantment> enchantment : present.keySet()) {
                String owed = Forged.owed(stack, enchantment);
                if (owed == null) {
                    continue;
                }
                int have = present.getLevel(enchantment);
                int ceiling = enchantment.value().getMaxLevel() + 1;
                if (have <= 0 || have >= ceiling) {
                    // Already at or past one-past-maximum: the mark stays unspent rather than
                    // lowering a level somebody else's mechanic put there.
                    continue;
                }
                int raised = Math.min(have + 1, ceiling);
                net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(
                        stack, mutable -> mutable.set(enchantment, raised));
                Forged.markUsed(stack, owed);
            }
        } finally {
            PAYING.set(false);
        }
    }
}
