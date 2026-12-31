package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Archery's Spoils: what an arrow kill drops arrives in the shooter's pack.
 *
 * <p>Nothing is added and nothing is multiplied. The same drops, in a different place. Archery is
 * the only weapon that kills at a distance, which means it is the only weapon whose kills are a
 * walk away, and this is the perk that pays for the walk. It is also what finally gives archery
 * something before level 300, which the pacing checker has complained about since the first build.
 *
 * <p>Drops do not exist yet when the game announces a death, so the collection waits two ticks and
 * then sweeps the spot. Only items younger than a few ticks are taken, so a pile that was already
 * lying there is left where it is rather than teleporting into the shooter's pack.
 *
 * <p>Anything that will not fit is left on the ground, which is the one case where the perk does
 * nothing and should: a full inventory is not a reason to delete a drop.
 */
public final class Spoils {

    /** How long to wait for the game to actually spawn the drops, in ticks. */
    private static final int SETTLE_TICKS = 2;

    /** How far from the body to sweep. Drops scatter by about half a block. */
    private static final double SWEEP_RADIUS = 2.0;

    /** How old a dropped item may be and still count as part of this kill, in ticks. */
    private static final int FRESH_WITHIN_TICKS = 8;

    /** One kill waiting to be swept up. */
    private record Pending(UUID shooter, ServerLevel level, Vec3 where, long sweepAt) {
    }

    private final SkillRegistry registry;
    private final List<Pending> pending = new ArrayList<>();

    public Spoils(SkillRegistry registry) {
        this.registry = registry;
    }

    /** Forget every pending sweep, for when a world closes. */
    public void clearAll() {
        pending.clear();
    }

    /**
     * A thing has died. Decide now whether its drops belong to the shooter, and sweep them later.
     *
     * <p>The chance is rolled here rather than at the sweep, so that a player cannot tell from the
     * delay whether the perk fired.
     */
    public void onDeath(LivingEntity victim, DamageSource source) {
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer shooter) || !Perks.earns(shooter)) {
            return;
        }
        if (!(source.getDirectEntity() instanceof AbstractArrow)) {
            return;
        }
        if (victim == shooter) {
            return;
        }

        SkillDefinition archery = registry.get("archery").orElse(null);
        if (archery == null) {
            return;
        }
        Perk perk = archery.perk("spoils").orElse(null);
        if (perk == null) {
            return;
        }

        double chance = Perks.value(shooter, archery, "spoils");
        if (Perks.times(chance, false, shooter.getRandom()) <= 0) {
            PerkLog.note(shooter, "Spoils " + PerkLog.chance(chance) + " no");
            return;
        }

        PerkLog.note(shooter, "Spoils " + PerkLog.chance(chance) + " claimed the drops");
        pending.add(new Pending(shooter.getUUID(), level, victim.position(),
                level.getGameTime() + SETTLE_TICKS));
    }

    /** Sweeps up anything whose waiting time is over. */
    public void tick(MinecraftServer server) {
        if (pending.isEmpty()) {
            return;
        }

        pending.removeIf(claim -> {
            if (claim.level().getGameTime() < claim.sweepAt()) {
                return false;
            }
            ServerPlayer shooter = server.getPlayerList().getPlayer(claim.shooter());
            if (shooter != null) {
                collect(claim.level(), shooter, claim.where());
            }
            return true;
        });
    }

    private void collect(ServerLevel level, ServerPlayer shooter, Vec3 where) {
        AABB around = new AABB(where, where).inflate(SWEEP_RADIUS);
        int taken = 0;

        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, around)) {
            if (item.isRemoved() || item.tickCount > FRESH_WITHIN_TICKS) {
                continue;
            }
            if (!shooter.getInventory().add(item.getItem())) {
                // No room. Leave it on the ground rather than lose it.
                continue;
            }
            if (item.getItem().isEmpty()) {
                item.discard();
            }
            taken++;
        }

        if (taken > 0) {
            PerkLog.note(shooter, "Spoils took " + taken + " drop(s) straight to the pack");
            Feedback.spoilsTaken(shooter);
        }
    }
}
