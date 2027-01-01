package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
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
                greaterImpact(player, victim, source, axes);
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
        Feedback.criticalHit(victim);
        DeferredDamage.queue(victim, source, (float) extra, player);
    }

    /**
     * Axes, Greater Impact: a quarter of blows against an unarmoured target hit harder and throw
     * it into the air.
     *
     * <p>Armour cancels it outright, which is mcMMO's own rule and the reason it never becomes a
     * way to keep a geared player permanently airborne. The launch is the point of the perk; the
     * two extra points of damage are almost incidental.
     */
    private void greaterImpact(ServerPlayer player, LivingEntity victim, DamageSource source,
                               SkillDefinition axes) {
        Perk perk = axes.perk("greater_impact").orElse(null);
        if (perk == null) {
            return;
        }
        double chance = Perks.value(player, axes, "greater_impact");
        if (chance <= 0.0) {
            return;
        }
        if (victim.getArmorValue() > 0) {
            PerkLog.note(player, "Greater Impact: armoured, so no launch");
            return;
        }
        if (Perks.times(chance, false, player.getRandom()) <= 0) {
            PerkLog.note(player, "Greater Impact " + PerkLog.chance(chance) + " no");
            return;
        }

        double extra = perk.extra("bonus_damage", 2.0);
        double power = perk.extra("launch_power", 0.5);
        PerkLog.note(player, "Greater Impact " + PerkLog.chance(chance) + " launched it and booked "
                + PerkLog.amount((float) extra));
        Feedback.launched(victim);
        victim.push(0.0, power, 0.0);
        // A mob's movement is the server's to simulate and is sent along with everything else. A
        // player's is not: their own client decides where they are, so the shove has to be told
        // to them directly or they never leave the ground.
        if (victim instanceof ServerPlayer launched) {
            launched.connection.send(new ClientboundSetEntityMotionPacket(launched));
        }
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
        Feedback.disarmed(victim);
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
            Feedback.momentumFull(player);
        } else if (unbroken < MOMENTUM_FULL_STREAK) {
            // Only while the streak is actually climbing. Past full strength the figure stops
            // changing, so a sound there would say nothing and would play on every swing forever.
            Feedback.momentumBuilding(player, streak, MOMENTUM_FULL_STREAK);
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
            Feedback.finished(victim);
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
        Feedback.crushed(victim);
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
        Feedback.crippled(victim);
        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, CRIPPLE_TICKS, 1));
    }

    /** Forgets a player's streak when they leave, so the map never outlives the session. */
    public void forget(UUID playerId) {
        streaks.remove(playerId);
    }
}
