package dev.badger.mcmmo.xp;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Acrobatics earns from falling: what the ground took, and what a roll or a dodge kept off you.
 *
 * <p>Three figures, all from the data. Damage actually taken from a fall pays per point, a roll
 * pays for every point it absorbed, and a dodge pays for every point it turned aside. Paying for
 * the damage prevented as well as the damage suffered is the point of the skill: getting better
 * at acrobatics must not mean earning less of it.
 *
 * <p>The three refusals the data lists are enforced here rather than merely described, because a
 * server with farms would otherwise have the skill solved by a drop chamber overnight.
 */
public final class AcrobaticsXp {

    /** How long two payouts may be apart and still belong to the same fall, in ticks. */
    private static final long SAME_FALL_WITHIN_TICKS = 5L;

    private static final int REMEMBER_AT_MOST = 512;

    private record Landing(long packedPos, long atTick, boolean paid) {
    }

    private static final Map<UUID, Landing> LAST_LANDING = new HashMap<>();

    private final ActionXp actions;

    public AcrobaticsXp(ActionXp actions) {
        this.actions = actions;
    }

    /** Fall damage that actually landed, including the part a roll let through. */
    public void onDamage(LivingEntity victim, DamageSource source, float damageTaken) {
        if (damageTaken <= 0.0f || !(victim instanceof ServerPlayer player)) {
            return;
        }
        if (!source.is(DamageTypeTags.IS_FALL)) {
            return;
        }
        if (!thisFallCounts(player)) {
            return;
        }
        actions.pay(player, "acrobatics", "fall_damage_taken_per_hp", damageTaken);
    }

    /** A roll came off: pay for every point of health it kept. */
    public void rolled(ServerPlayer player, float absorbed) {
        if (absorbed <= 0.0f || !thisFallCounts(player)) {
            return;
        }
        actions.pay(player, "acrobatics", "roll_success_per_hp", absorbed);
    }

    /**
     * A dodge came off: pay for every point of health it turned aside.
     *
     * <p>No fall is involved, so none of the fall refusals apply.
     */
    public void dodged(ServerPlayer player, float prevented) {
        if (prevented <= 0.0f) {
            return;
        }
        actions.pay(player, "acrobatics", "dodge_success_per_hp", prevented);
    }

    /** Forget every landing, for when a world closes. */
    public static void clearAll() {
        LAST_LANDING.clear();
    }

    /**
     * Whether this fall earns anything at all.
     *
     * <p>Decided once per fall and then reused, because one fall pays twice: a roll pays for what
     * it absorbed and the damage that still landed pays for itself a tick later. Two payouts
     * within a few ticks of each other, at the same spot, are that one fall.
     */
    private boolean thisFallCounts(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }

        // A pearl in hand means the fall was deliberate and free, and a boat or minecart took the
        // fall instead of the player. Both are the data's own refusals, word for word.
        if (player.isPassenger()) {
            return false;
        }
        if (player.getMainHandItem().is(Items.ENDER_PEARL)
                || player.getOffhandItem().is(Items.ENDER_PEARL)) {
            return false;
        }

        long now = level.getGameTime();
        long here = BlockPos.containing(player.position()).asLong();
        Landing last = LAST_LANDING.get(player.getUUID());

        if (last != null && last.packedPos() == here
                && now - last.atTick() <= SAME_FALL_WITHIN_TICKS) {
            // The same fall, still being paid out. Keep the decision already made.
            return last.paid();
        }

        // A new fall. Landing on the very spot you last landed on is a drop chamber, not
        // acrobatics, so it earns nothing; moving somewhere else makes it count again.
        boolean counts = last == null || last.packedPos() != here;
        if (LAST_LANDING.size() >= REMEMBER_AT_MOST) {
            LAST_LANDING.clear();
        }
        LAST_LANDING.put(player.getUUID(), new Landing(here, now, counts));
        return counts;
    }
}
