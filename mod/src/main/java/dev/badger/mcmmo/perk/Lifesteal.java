package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Swords: a share of the damage you deal comes back as health.
 *
 * <p>This one adds rather than intercepts, which is why it is among the first built. Nothing in
 * the game's own damage calculation is touched; the player is simply healed afterwards, so there
 * is no chance of the mod and the game disagreeing about how hard a hit landed.
 *
 * <p>Melee only. An arrow belongs to archery and a thrown trident belongs to nothing, so neither
 * should be feeding a sword perk, however the player happens to be holding their sword.
 */
public final class Lifesteal {
    private final SkillRegistry registry;

    public Lifesteal(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onDamage(LivingEntity victim, DamageSource source, float damageTaken) {
        if (damageTaken <= 0.0f || victim.level().isClientSide()) {
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!Perks.earns(player) || victim == player) {
            return;
        }
        if (source.getDirectEntity() != source.getEntity()) {
            return;
        }

        String held = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).getPath();
        if (!held.endsWith("_sword")) {
            return;
        }

        SkillDefinition swords = registry.get("swords").orElse(null);
        if (swords == null) {
            return;
        }

        double percent = Perks.value(player, swords, "lifesteal");
        if (percent <= 0.0) {
            return;
        }

        float healed = (float) (damageTaken * percent / 100.0);
        if (healed > 0.0f) {
            PerkLog.note(player, "Lifesteal " + PerkLog.chance(percent) + " healed "
                    + PerkLog.amount(healed)
                    + (DeferredDamage.isApplying() ? " (from the booked hit)" : ""));
            Feedback.healed(player);
            player.heal(healed);
        }
    }
}
