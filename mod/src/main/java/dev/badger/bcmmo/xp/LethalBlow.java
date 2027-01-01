package dev.badger.bcmmo.xp;

import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * How much health a mob had left when the blow that killed it landed.
 *
 * <p>The game's own hit event is not fired for a killing blow. Fabric skips it on purpose: the
 * code reads <em>if the victim is not dead or dying, tell the mods</em>, so the one hit that
 * matters most is the one nothing hears about. Every perk and every point of experience that
 * hangs off a hit therefore missed every kill, which is exactly as inconsistent as it sounds: a
 * weak mob that dies in one blow paid nothing at all, while the same mob survived one hit and
 * paid in full.
 *
 * <p>The death event does fire, but it carries no damage figure, so there is nothing to pay on.
 * This fills that gap. Every hit that is about to be processed records what the victim had left
 * beforehand; when a death follows, that figure is the health the blow actually took, because a
 * dead mob lost all of it.
 *
 * <p>Taking the health rather than the damage also settles overkill for free. A blow of eighty
 * on a mob with twenty left pays for twenty, which is what was really done to it, so a heavily
 * enchanted weapon cannot be paid four times over for killing a chicken.
 */
public final class LethalBlow {

    /**
     * How many victims to remember at once.
     *
     * <p>A record is written on every hit and read at most once, so this only has to cover the
     * mobs being hit at this moment. The cap exists so that a record never written off by a death
     * cannot pile up without limit.
     */
    private static final int REMEMBER_AT_MOST = 2048;

    private static final Map<UUID, Float> HEALTH_BEFORE_BLOW = new HashMap<>();

    private LethalBlow() {
    }

    /** Note what this victim has left, just before a hit is worked out. */
    public static void remember(LivingEntity victim) {
        if (victim.level().isClientSide()) {
            return;
        }
        if (HEALTH_BEFORE_BLOW.size() >= REMEMBER_AT_MOST) {
            HEALTH_BEFORE_BLOW.clear();
        }
        HEALTH_BEFORE_BLOW.put(victim.getUUID(), victim.getHealth());
    }

    /**
     * What the killing blow took, and forget it.
     *
     * @return the health the victim had before its last hit, or zero when there is no record.
     */
    public static float take(LivingEntity victim) {
        Float remembered = HEALTH_BEFORE_BLOW.remove(victim.getUUID());
        if (remembered == null) {
            return 0.0f;
        }
        return Math.max(0.0f, remembered);
    }

    /** Drop every record, for when a world closes. */
    public static void clearAll() {
        HEALTH_BEFORE_BLOW.clear();
    }
}
