package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import dev.badger.mcmmo.xp.AcrobaticsXp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Acrobatics: the two perks that reduce what arrives rather than add to what you deal.
 *
 * <p>The game will let a mod refuse a hit outright but not shrink one, so both of these refuse the
 * hit and then book the part that should still land through {@link DeferredDamage}. A tick later
 * the player takes the reduced amount, which from the inside is one softened blow.
 *
 * <p>Refusing and re-booking is also what makes these safe where simply healing afterwards would
 * not be: a hit that would have killed never lands at all, so there is no moment where the player
 * is dead and waiting to be put right.
 */
public final class DefencePerks {

    /**
     * When each player last dodged, so a pinned player cannot dodge every blow at once.
     *
     * <p>Without this, five mobs attacking together each roll the chance separately, so the
     * player who is in the most trouble is the one the perk helps most. A short recovery makes
     * being surrounded dangerous again, which is the whole reason being surrounded is bad.
     */
    private static final Map<UUID, Long> LAST_DODGE = new HashMap<>();

    private final SkillRegistry registry;
    private final AcrobaticsXp acrobaticsXp;

    public DefencePerks(SkillRegistry registry, AcrobaticsXp acrobaticsXp) {
        this.registry = registry;
        this.acrobaticsXp = acrobaticsXp;
    }

    /** Forget every dodge, for when a world closes. */
    public static void clearAll() {
        LAST_DODGE.clear();
    }

    /**
     * @return false to refuse the hit, which is what the game's event asks for
     */
    public boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (amount <= 0.0f || DeferredDamage.isApplying()) {
            return true;
        }
        if (!(entity instanceof ServerPlayer player) || !Perks.earns(player)) {
            return true;
        }

        SkillDefinition acrobatics = registry.get("acrobatics").orElse(null);
        if (acrobatics == null) {
            return true;
        }

        if (source.is(DamageTypeTags.IS_FALL)) {
            return roll(player, source, amount, acrobatics);
        }
        if (source.getEntity() != null) {
            return dodge(player, source, amount, acrobatics);
        }
        return true;
    }

    /**
     * Roll: takes a fixed bite out of a fall, doubled when the player is sneaking as they land.
     *
     * <p>This is not fall immunity, and mcMMO is careful that it never becomes one. A plain roll
     * absorbs seven points and a graceful one fourteen; anything past that still hurts, which is
     * why the perk needs no slow tail at high levels.
     */
    private boolean roll(ServerPlayer player, DamageSource source, float amount,
                         SkillDefinition acrobatics) {
        Perk perk = acrobatics.perk("roll").orElse(null);
        if (perk == null) {
            return true;
        }

        boolean graceful = player.isShiftKeyDown();
        double chance = Perks.value(player, acrobatics, "roll") * (graceful ? 2.0 : 1.0);
        PerkLog.note(player, "fell for " + PerkLog.amount(amount)
                + (graceful ? ", sneaking" : ""));
        if (Perks.times(chance, false, player.getRandom()) <= 0) {
            PerkLog.note(player, "Roll " + PerkLog.chance(chance) + " no");
            return true;
        }

        Feedback.turnedAside(player, false);

        float absorbed = graceful ? 14.0f : 7.0f;
        if (amount <= absorbed) {
            PerkLog.note(player, "Roll " + PerkLog.chance(chance) + " absorbed all "
                    + PerkLog.amount(amount) + " of it");
            // Paid for what it actually kept off, which here is the whole fall.
            acrobaticsXp.rolled(player, amount);
            return false;
        }
        PerkLog.note(player, "Roll " + PerkLog.chance(chance) + " absorbed "
                + PerkLog.amount(absorbed) + ", booked " + PerkLog.amount(amount - absorbed));
        acrobaticsXp.rolled(player, absorbed);
        DeferredDamage.queue(player, source, amount - absorbed, player);
        return false;
    }

    /**
     * Dodge: halves a hit rather than avoiding it.
     *
     * <p>Halving rather than avoiding is mcMMO's safest decision in the whole skill, and it is kept
     * exactly. It also stands down when half the hit would still be fatal, because a perk that
     * decides whether a player lives or dies on a coin toss is not a perk, it is a lottery.
     */
    private boolean dodge(ServerPlayer player, DamageSource source, float amount,
                          SkillDefinition acrobatics) {
        Perk perk = acrobatics.perk("dodge").orElse(null);
        if (perk == null) {
            return true;
        }

        float halved = amount / 2.0f;
        PerkLog.note(player, "took " + PerkLog.amount(amount));
        if (halved >= player.getHealth()) {
            PerkLog.note(player, "Dodge stood down: half would still be fatal");
            return true;
        }

        // The recovery window, named by the data rather than chosen here.
        long cooldown = (long) perk.extra("cooldown_ticks", 0.0);
        long now = player.level() instanceof ServerLevel level ? level.getGameTime() : 0L;
        if (cooldown > 0L && now > 0L) {
            Long last = LAST_DODGE.get(player.getUUID());
            if (last != null && now - last < cooldown) {
                PerkLog.note(player, "Dodge still recovering, "
                        + (cooldown - (now - last)) + " ticks left");
                return true;
            }
        }

        double chance = Perks.value(player, acrobatics, "dodge");
        if (Perks.times(chance, false, player.getRandom()) <= 0) {
            PerkLog.note(player, "Dodge " + PerkLog.chance(chance) + " no");
            return true;
        }

        if (now > 0L) {
            LAST_DODGE.put(player.getUUID(), now);
        }
        PerkLog.note(player, "Dodge " + PerkLog.chance(chance) + " halved to "
                + PerkLog.amount(halved));
        Feedback.turnedAside(player, true);
        // Halving a hit keeps off exactly the half that is not re-booked.
        acrobaticsXp.dodged(player, amount - halved);
        DeferredDamage.queue(player, source, halved, player);
        return false;
    }
}
