package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Maces, Ground Pound: a mace slam throws everything nearby away from the landing.
 *
 * <p>This was abandoned once and is worth explaining. A mace hit is only a slam if the player was
 * falling, and the game has already reset the fall by the time it reports the hit, so asking
 * "was that a slam?" after the fact always answers no. The way round it is not to ask afterwards:
 * the mod watches the fall every tick while the player is in the air and keeps the last height
 * they fell from, which is still there a tick later when the hit arrives.
 *
 * <p>The shockwave pushes rather than damages. The mace's own slam damage already scales with the
 * fall, and vanilla's wind burst already throws the thing that was hit; what neither does is move
 * everything <em>else</em>, which is what makes a slam read as a slam rather than a heavy hit.
 *
 * <p>Mobs only. Throwing another player across the ground without their client agreeing is how
 * rubber-banding happens, and nothing in the design asks for it.
 */
public final class GroundPound {
    /** Below this a step off a block would count as a slam, which would make it constant. */
    private static final double SLAM_FALL = 1.5;

    /** How long a remembered fall stays usable, in ticks. */
    private static final long FALL_MEMORY_TICKS = 10;

    private final SkillRegistry registry;
    private final Map<UUID, Fall> falls = new HashMap<>();
    private long ticks;

    public GroundPound(SkillRegistry registry) {
        this.registry = registry;
    }

    private record Fall(double distance, long atTick) {
    }

    public void forget(UUID playerId) {
        falls.remove(playerId);
    }

    /** Remembers how far each airborne player has fallen, because the game will forget. */
    public void tick(MinecraftServer server) {
        ticks++;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.onGround() && player.fallDistance > SLAM_FALL) {
                falls.put(player.getUUID(), new Fall(player.fallDistance, ticks));
            }
        }
    }

    public void onDamage(LivingEntity victim, DamageSource source, float damageTaken) {
        if (damageTaken <= 0.0f || DeferredDamage.isApplying()) {
            return;
        }
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer player) || !Perks.earns(player)) {
            return;
        }
        if (victim == player || source.getDirectEntity() != source.getEntity()) {
            return;
        }
        if (!BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem())
                .getPath().equals("mace")) {
            return;
        }

        Fall fall = falls.remove(player.getUUID());
        if (fall == null || ticks - fall.atTick() > FALL_MEMORY_TICKS) {
            return;
        }

        SkillDefinition maces = registry.get("maces").orElse(null);
        if (maces == null) {
            return;
        }
        double radius = Perks.value(player, maces, "ground_pound");
        if (radius <= 0.0) {
            return;
        }

        int thrown = shove(level, victim, radius);
        PerkLog.note(player, "Ground Pound fell " + PerkLog.amount(fall.distance())
                + ", radius " + PerkLog.amount(radius) + ", threw " + thrown);
        if (thrown > 0) {
            Feedback.shockwave(victim, radius);
        }
    }

    /** Pushes everything but the thing that was hit away from the landing point. */
    private static int shove(ServerLevel level, LivingEntity struck, double radius) {
        Vec3 centre = struck.position();
        AABB area = new AABB(centre, centre).inflate(radius);
        int thrown = 0;

        for (Mob mob : level.getEntities(
                net.minecraft.world.level.entity.EntityTypeTest.forClass(Mob.class),
                candidate -> candidate.isAlive() && candidate.getBoundingBox().intersects(area))) {
            if (mob == struck) {
                continue;
            }
            Vec3 away = mob.position().subtract(centre);
            double distance = away.length();
            if (distance > radius) {
                continue;
            }

            // Closer entities are thrown harder, and everything is thrown upwards as well as out,
            // because a shockwave that only slides things sideways reads as a shove.
            double strength = 0.9 * (1.0 - distance / radius) + 0.1;
            Vec3 push = (distance < 0.1 ? new Vec3(0.0, 1.0, 0.0) : away.normalize())
                    .scale(strength)
                    .add(0.0, 0.4 * strength, 0.0);
            mob.push(push.x, push.y, push.z);
            thrown++;
        }
        return thrown;
    }
}
