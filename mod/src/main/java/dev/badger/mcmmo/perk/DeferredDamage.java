package dev.badger.mcmmo.perk;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Damage that a perk wants dealt, applied on the next server tick rather than at once.
 *
 * <p>Several perks change how hard a hit lands: a critical strike, a mace's crush, a sword's
 * momentum, an execution, a dodge that halves what arrives. The game offers no way to resize a
 * hit that is already being worked out, so the mod deals a second, separate hit instead.
 *
 * <p>Dealing it immediately would mean calling into the damage pipeline while the pipeline is
 * halfway through the first hit, which is exactly the kind of re-entrancy that produces
 * impossible-looking bugs. One tick of delay is a twentieth of a second, invisible to a player,
 * and it removes the problem entirely rather than guarding against it.
 *
 * <p>While the queue drains, {@link #isApplying()} is true, so the perks ignore their own handiwork
 * and nothing can set off a chain of criticals.
 */
public final class DeferredDamage {
    private record Pending(LivingEntity target, DamageSource source, float amount) {
    }

    private static final List<Pending> QUEUE = new ArrayList<>();

    private static boolean applying;

    private DeferredDamage() {
    }

    /** True while the queue is being applied, so a perk can tell its own hit from a real one. */
    public static boolean isApplying() {
        return applying;
    }

    public static void queue(LivingEntity target, DamageSource source, float amount) {
        if (amount > 0.0f) {
            QUEUE.add(new Pending(target, source, amount));
        }
    }

    public static void tick(MinecraftServer server) {
        if (QUEUE.isEmpty()) {
            return;
        }

        List<Pending> due = List.copyOf(QUEUE);
        QUEUE.clear();

        applying = true;
        try {
            for (Pending pending : due) {
                LivingEntity target = pending.target();
                if (!target.isAlive() || target.isRemoved()) {
                    continue;
                }
                if (!(target.level() instanceof ServerLevel level)) {
                    continue;
                }
                // The first hit left the target briefly immune, which is what stops a sword
                // hitting twice in a tick. This hit is meant to be part of that same blow, so
                // the immunity is cleared for it rather than worked around.
                target.setInvulnerableTime(0);
                target.hurtServer(level, pending.source(), pending.amount());
            }
        } finally {
            applying = false;
        }
    }
}
