package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Ability;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The two abilities that pass part of a blow on to whatever is standing nearby: Serrated Strikes
 * and Skull Splitter.
 *
 * <p>One class, told which skill it is working for, because they are the same mechanic with
 * different numbers. Swords reach a number of extra targets set by the blade's material, which is
 * mcMMO's rule and is written as a table in the skill file. Axes reach a flat maximum and add a
 * knockback shockwave, which mcMMO has no equivalent of and is the reason an axe window feels
 * different from a sword one.
 *
 * <p><b>Why the extra damage is queued rather than dealt.</b> The game is in the middle of
 * resolving a blow when this runs, and hitting a second mob from inside that is how a mod ends up
 * in a loop: the second hit reports back, which splashes again. {@link DeferredDamage} holds the
 * extra hits until the end of the tick and marks them as its own, so they land once and set off
 * nothing further.
 */
public final class SplashStrikes {
    private final SkillRegistry registry;
    private final AbilityEngine engine;
    private final String skillId;

    public SplashStrikes(SkillRegistry registry, AbilityEngine engine, String skillId) {
        this.registry = registry;
        this.engine = engine;
        this.skillId = skillId;
    }

    public void onDamage(LivingEntity victim, DamageSource source, float damageTaken) {
        if (damageTaken <= 0.0f || DeferredDamage.isApplying()) {
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer player) || victim == player) {
            return;
        }
        if (!(victim.level() instanceof ServerLevel level) || !Perks.earns(player)) {
            return;
        }
        // The blow has to come from the weapon itself, not from something the player threw.
        if (source.getDirectEntity() != source.getEntity()) {
            return;
        }

        SkillDefinition skill = registry.get(skillId).orElse(null);
        Ability ability = skill == null ? null : skill.activeAbility().orElse(null);
        if (ability == null) {
            return;
        }

        String item = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).getPath();
        if (!matches(item, ability.tool())) {
            return;
        }

        // Either the window is already open, or this very blow is what opens it.
        if (!engine.isActive(player, skillId) && engine.spend(player, skillId) <= 0) {
            return;
        }

        double radius = ability.number("splash_radius", 2.5);
        float share = (float) (damageTaken * ability.number("splash_percent", 25) / 100.0);
        if (share <= 0.0f || radius <= 0.0) {
            return;
        }

        int allowed = ability.targetsByMaterial().isEmpty()
                ? (int) Math.round(ability.number("max_targets", 4))
                : ability.targetsFor(item, 4);
        if (allowed <= 0) {
            return;
        }

        List<Mob> nearby = near(level, victim, radius);
        int struck = 0;
        for (Mob mob : nearby) {
            if (struck >= allowed) {
                break;
            }
            DeferredDamage.queue(mob, player.damageSources().playerAttack(player), share, player);
            struck++;
        }

        double knockback = ability.number("knockback", 0.0);
        int thrown = knockback > 0.0 ? shove(nearby, victim.position(), radius, knockback) : 0;

        if (struck > 0 || thrown > 0) {
            PerkLog.note(player, ability.name() + " hit " + struck + " more for "
                    + PerkLog.amount(share) + (thrown > 0 ? ", threw " + thrown : ""));
            if (thrown > 0) {
                Feedback.shockwave(victim, radius);
            } else {
                Feedback.finished(victim);
            }
        }
    }

    /** Everything alive within reach of the thing that was hit, nearest first, minus that thing. */
    private static List<Mob> near(ServerLevel level, LivingEntity struck, double radius) {
        Vec3 centre = struck.position();
        AABB area = new AABB(centre, centre).inflate(radius);
        List<Mob> found = new ArrayList<>();
        for (Mob mob : level.getEntities(EntityTypeTest.forClass(Mob.class),
                candidate -> candidate.isAlive() && candidate.getBoundingBox().intersects(area))) {
            if (mob != struck && mob.position().distanceTo(centre) <= radius) {
                found.add(mob);
            }
        }
        found.sort(Comparator.comparingDouble(mob -> mob.position().distanceTo(centre)));
        return found;
    }

    /** Pushes everything caught in the shockwave away from the blow. */
    private static int shove(List<Mob> caught, Vec3 centre, double radius, double strength) {
        int thrown = 0;
        for (Mob mob : caught) {
            Vec3 away = mob.position().subtract(centre);
            double distance = away.length();
            double force = strength * (1.0 - distance / radius);
            if (force <= 0.0) {
                continue;
            }
            Vec3 push = (distance < 0.1 ? new Vec3(0.0, 1.0, 0.0) : away.normalize())
                    .scale(force)
                    .add(0.0, 0.4 * force, 0.0);
            mob.push(push.x, push.y, push.z);
            thrown++;
        }
        return thrown;
    }

    private static boolean matches(String itemPath, String tool) {
        if (tool.isEmpty()) {
            return false;
        }
        return tool.startsWith("_") ? itemPath.endsWith(tool) : itemPath.equals(tool);
    }
}
