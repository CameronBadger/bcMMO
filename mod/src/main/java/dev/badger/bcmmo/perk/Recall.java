package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;

/**
 * Archery, Recall: an arrow that has landed comes back on its own.
 *
 * <p>Arrow Retrieval covers the arrows that hit something. This covers the ones that missed, which
 * on open ground is most of them, and which otherwise mean walking the length of the shot to pick
 * up two arrows out of five.
 *
 * <p>It is deliberately not Infinity. Infinity never spends the arrow at all and refuses to work
 * on tipped or spectral arrows; this spends the arrow, lets it fly, and then recovers the one that
 * was actually fired, whatever kind it was.
 *
 * <p>Arrows are found by looking, once a second, for the player's own arrows that have stopped
 * moving. The game marks a landed arrow privately, so "stopped moving and has been alive a moment"
 * stands in for it: an arrow in flight always has speed, and an arrow in the ground never does.
 */
public final class Recall {
    /** How often to look, in ticks. A second is far below anything a player would notice. */
    private static final int SWEEP_EVERY = 20;

    /** How far from the player an arrow may be and still come back. */
    private static final double REACH = 96.0;

    /** Below this speed an arrow is not flying any more. */
    private static final double STOPPED = 1.0E-4;

    /** Ticks an arrow must have existed before it can be judged to have landed. */
    private static final int SETTLED_AFTER = 10;

    private final SkillRegistry registry;
    private int ticks;

    public Recall(SkillRegistry registry) {
        this.registry = registry;
    }

    public void tick(MinecraftServer server) {
        if (++ticks % SWEEP_EVERY != 0) {
            return;
        }

        SkillDefinition archery = registry.get("archery").orElse(null);
        if (archery == null) {
            return;
        }
        Perk perk = archery.perk("recall").orElse(null);
        if (perk == null) {
            return;
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!Perks.earns(player) || !(player.level() instanceof ServerLevel level)) {
                continue;
            }
            double percent = Perks.value(player, archery, "recall");
            if (percent <= 0.0) {
                continue;
            }
            recallFor(level, player, perk, percent);
        }
    }

    private static void recallFor(ServerLevel level, ServerPlayer player, Perk perk,
                                  double percent) {
        for (AbstractArrow arrow : level.getEntities(
                EntityTypeTest.forClass(AbstractArrow.class),
                candidate -> landed(candidate) && belongsTo(candidate, player))) {

            if (arrow.distanceToSqr(player) > REACH * REACH) {
                continue;
            }

            // Spend the arrow's one chance whatever the roll says, so a landed arrow is not
            // rolled for again every second until it happens to succeed.
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;

            if (Perks.times(percent, perk.cascades(), player.getRandom()) <= 0) {
                continue;
            }

            ItemStack recovered = arrow.getPickupItemStackOrigin().copy();
            if (recovered.isEmpty()) {
                continue;
            }
            recovered.setCount(1);
            if (!player.addItem(recovered)) {
                continue;
            }

            arrow.discard();
            PerkLog.note(player, "Recall " + PerkLog.chance(percent) + " brought an arrow back");
            Feedback.arrowBack(player);
        }
    }

    /** An arrow that is not moving and has been in the world long enough to have stopped. */
    private static boolean landed(AbstractArrow arrow) {
        return !(arrow instanceof ThrownTrident)
                && arrow.isAlive()
                && arrow.tickCount > SETTLED_AFTER
                && arrow.pickup == AbstractArrow.Pickup.ALLOWED
                && arrow.getDeltaMovement().lengthSqr() < STOPPED;
    }

    private static boolean belongsTo(AbstractArrow arrow, ServerPlayer player) {
        return arrow.getOwner() == player;
    }
}
