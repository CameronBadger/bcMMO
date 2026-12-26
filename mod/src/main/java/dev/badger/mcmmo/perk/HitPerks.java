package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Everything a weapon perk does to the thing it just hit.
 *
 * <p>These all hang off the one event the game fires after a hit has landed, so they are gathered
 * here rather than scattered across seven classes that would each repeat the same six guards.
 *
 * <p>Anything that changes how hard the hit landed is queued through {@link DeferredDamage} and
 * arrives a tick later, because the game gives no way to resize a blow it is already working out.
 */
public final class HitPerks {
    /** How many unbroken hits Momentum counts before it is at full strength. */
    private static final int MOMENTUM_FULL_STREAK = 5;

    /** How long Cripple's slowness lasts, in ticks. */
    private static final int CRIPPLE_TICKS = 3 * 20;

    private final SkillRegistry registry;

    /** Unbroken hits per player, for Momentum. Cleared the moment the player takes damage. */
    private final Map<UUID, Integer> streaks = new HashMap<>();

    public HitPerks(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onDamage(LivingEntity victim, DamageSource source, float damageTaken) {
        if (damageTaken <= 0.0f || !(victim.level() instanceof ServerLevel)) {
            return;
        }

        // A player who just took a hit loses their streak, whatever hit them.
        if (victim instanceof ServerPlayer hurt) {
            streaks.remove(hurt.getUUID());
        }

        // Our own follow-up hit must not set off another one.
        if (DeferredDamage.isApplying()) {
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer player) || !Perks.earns(player)) {
            return;
        }
        if (victim == player || source.getDirectEntity() != source.getEntity()) {
            return;
        }

        String held = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).getPath();
        PerkLog.note(player, "hit " + victim.getName().getString()
                + " for " + PerkLog.amount(damageTaken) + " with " + held);

        if (held.endsWith("_axe")) {
            registry.get("axes").ifPresent(axes -> {
                criticalStrike(player, victim, source, damageTaken, axes);
                disarm(player, victim, axes);
            });
        } else if (held.endsWith("_sword")) {
            registry.get("swords").ifPresent(swords -> {
                momentum(player, victim, source, swords);
                finisher(player, victim, source, damageTaken, swords);
            });
        } else if (held.equals("mace")) {
            registry.get("maces").ifPresent(maces -> {
                crush(player, victim, source, damageTaken, maces);
                cripple(player, victim, maces);
            });
        } else {
            PerkLog.note(player, "no weapon perks for this item");
        }
    }

    /** Axes: a chance for the hit to land as a multiple of itself. */
    private void criticalStrike(ServerPlayer player, LivingEntity victim, DamageSource source,
                                float damageTaken, SkillDefinition axes) {
        Perk perk = axes.perk("critical_strikes").orElse(null);
        if (perk == null) {
            return;
        }
        double chance = Perks.value(player, axes, "critical_strikes");
        if (Perks.times(chance, perk.cascades(), player.getRandom()) <= 0) {
            PerkLog.note(player, "Critical Strikes " + PerkLog.chance(chance) + " no");
            return;
        }
        double multiplier = perk.extra("critical_multiplier", 2.0);
        double extra = damageTaken * (multiplier - 1.0);
        PerkLog.note(player, "Critical Strikes " + PerkLog.chance(chance)
                + " booked " + PerkLog.amount(extra));
        // The game's own critical-hit sound and sparks, because that is exactly what happened.
        Feedback.sound(victim, SoundEvents.PLAYER_ATTACK_CRIT, 1.0f, 1.0f);
        Feedback.particles(victim, ParticleTypes.CRIT, 12, 0.3);
        DeferredDamage.queue(victim, source, (float) extra, player);
    }

    /** Axes: a chance to take the weapon out of a mob's hand, so a ranged enemy stops shooting. */
    private void disarm(ServerPlayer player, LivingEntity victim, SkillDefinition axes) {
        if (!(victim instanceof Mob mob) || victim instanceof ServerPlayer) {
            return;
        }
        Perk perk = axes.perk("disarm").orElse(null);
        if (perk == null) {
            return;
        }
        ItemStack weapon = mob.getItemBySlot(EquipmentSlot.MAINHAND);
        if (weapon.isEmpty()) {
            PerkLog.note(player, "Disarm: nothing in its hand");
            return;
        }
        double chance = Perks.value(player, axes, "disarm");
        if (Perks.times(chance, perk.cascades(), player.getRandom()) <= 0) {
            PerkLog.note(player, "Disarm " + PerkLog.chance(chance) + " no");
            return;
        }

        PerkLog.note(player, "Disarm " + PerkLog.chance(chance) + " dropped its weapon");
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        if (mob.level() instanceof ServerLevel level) {
            mob.spawnAtLocation(level, weapon.copy());
        }
    }

    /** Swords: flat extra damage that builds over unbroken hits and resets the moment you are hit. */
    private void momentum(ServerPlayer player, LivingEntity victim, DamageSource source,
                          SkillDefinition swords) {
        double full = Perks.value(player, swords, "momentum");
        if (full <= 0.0) {
            return;
        }
        int unbroken = streaks.merge(player.getUUID(), 1, Integer::sum);
        int streak = Math.min(MOMENTUM_FULL_STREAK, unbroken);
        if (unbroken == MOMENTUM_FULL_STREAK) {
            // Once, on the hit that reaches full strength. Momentum adds to every sword blow, so
            // marking every one of them would be noise rather than information.
            Feedback.sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.8f, 1.2f);
        }
        double extra = full * streak / MOMENTUM_FULL_STREAK;
        PerkLog.note(player, "Momentum streak " + streak + "/" + MOMENTUM_FULL_STREAK
                + " booked " + PerkLog.amount(extra));
        DeferredDamage.queue(victim, source, (float) extra, player);
    }

    /** Swords: a mob already below a share of its health dies outright. */
    private void finisher(ServerPlayer player, LivingEntity victim, DamageSource source,
                          float damageTaken, SkillDefinition swords) {
        if (victim instanceof ServerPlayer) {
            return;
        }
        double percent = Perks.value(player, swords, "finisher");
        if (percent <= 0.0 || !victim.isAlive()) {
            return;
        }
        float threshold = (float) (victim.getMaxHealth() * percent / 100.0);
        if (victim.getHealth() > 0.0f && victim.getHealth() <= threshold) {
            PerkLog.note(player, "Finisher: " + PerkLog.amount(victim.getHealth())
                    + " left, under " + PerkLog.amount(threshold) + ", finished");
            // The crit sound dropped low, which reads as heavier than an ordinary critical.
            Feedback.sound(victim, SoundEvents.PLAYER_ATTACK_CRIT, 1.0f, 0.6f);
            Feedback.particles(victim, ParticleTypes.ENCHANTED_HIT, 16, 0.4);
            DeferredDamage.queue(victim, source, victim.getHealth(), player);
        } else {
            PerkLog.note(player, "Finisher: " + PerkLog.amount(victim.getHealth())
                    + " left, needs " + PerkLog.amount(threshold));
        }
    }

    /** Maces: a small percentage on top of a hit whose damage already scales with the fall. */
    private void crush(ServerPlayer player, LivingEntity victim, DamageSource source,
                       float damageTaken, SkillDefinition maces) {
        double percent = Perks.value(player, maces, "crush");
        if (percent <= 0.0) {
            return;
        }
        double extra = damageTaken * percent / 100.0;
        PerkLog.note(player, "Crush " + PerkLog.chance(percent)
                + " of the hit booked " + PerkLog.amount(extra));
        DeferredDamage.queue(victim, source, (float) extra, player);
    }

    /**
     * Maces: a chance of slowness on hit.
     *
     * <p>mcMMO scales this by how far the attack cooldown had recharged. That figure has already
     * been reset by the time the game reports the hit, so this does not scale it. The deviation is
     * recorded in the design document rather than faked.
     */
    private void cripple(ServerPlayer player, LivingEntity victim, SkillDefinition maces) {
        Perk perk = maces.perk("cripple").orElse(null);
        if (perk == null) {
            return;
        }
        double chance = Perks.value(player, maces, "cripple");
        if (Perks.times(chance, perk.cascades(), player.getRandom()) <= 0) {
            PerkLog.note(player, "Cripple " + PerkLog.chance(chance) + " no");
            return;
        }
        PerkLog.note(player, "Cripple " + PerkLog.chance(chance) + " slowed it");
        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, CRIPPLE_TICKS, 1));
    }

    /** Forgets a player's streak when they leave, so the map never outlives the session. */
    public void forget(UUID playerId) {
        streaks.remove(playerId);
    }
}
