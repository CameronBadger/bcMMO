package dev.badger.mcmmo.mixin;

import dev.badger.mcmmo.perk.PerkValues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Mending Efficiency: each experience orb Mending swallows repairs more.
 *
 * <p>This perk matters because experience is the one thing still scarce on a server with farms.
 * Mending already turns orbs into durability at a fixed rate; the perk raises that rate, so the
 * same orb goes further and a player spends less of their day standing at a grinder.
 *
 * <p>The game works out how much durability an orb is worth in one call, and this redirects that
 * call to multiply the answer. Redirecting the sum rather than injecting around it means the
 * orb's own accounting is untouched: whatever is left over after the repair still goes to the
 * player as experience, exactly as it did, so no experience is created or destroyed.
 *
 * <p>The player comes from the enclosing method's own arguments, which a redirect is allowed to
 * ask for by listing them after its own. That is exact: it is the player absorbing this orb, not
 * a guess at whoever happens to be standing nearby.
 */
@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
    @Redirect(method = "repairPlayerItems",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;"
                            + "modifyDurabilityToRepairFromXp"
                            + "(Lnet/minecraft/server/level/ServerLevel;"
                            + "Lnet/minecraft/world/item/ItemStack;I)I"))
    private int mcmmo$mendingEfficiency(ServerLevel level, ItemStack stack, int xp,
                                        ServerPlayer player, int orbValue) {
        int vanilla = EnchantmentHelper.modifyDurabilityToRepairFromXp(level, stack, xp);
        if (player == null) {
            return vanilla;
        }

        // Written in the data as the percentage ADDED, so 100% is twice the vanilla repair.
        double added = PerkValues.of(player, "smithing", "mending_efficiency");
        if (added <= 0.0) {
            return vanilla;
        }
        return (int) Math.round(vanilla * (1.0 + added / 100.0));
    }
}
