package dev.badger.bcmmo.xp;

import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.player.PlayerSkills;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Turns damage dealt into experience for the weapon that dealt it.
 *
 * <p>Payment follows damage actually landed rather than kills, which is why a player who commits
 * to one weapon earns all of it. A farmed mob fades out through the skill's own fading table.
 */
public final class CombatXp {
    private final SkillRegistry registry;

    public CombatXp(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onDamage(LivingEntity victim, DamageSource source, float damageTaken) {
        if (damageTaken <= 0.0f || victim.level().isClientSide()) {
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isSpectator() || player.isCreative() || victim == player) {
            return;
        }

        Optional<SkillDefinition> skill = skillForWeapon(player.getMainHandItem(), source);
        if (skill.isEmpty()) {
            return;
        }

        SkillDefinition definition = skill.get();
        String victimId = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        double level = PlayerSkills.level(player, definition);

        double payout = damageTaken
                * definition.xp.perDamagePoint
                * definition.xp.targetMultipliers.getOrDefault(victimId, 1.0)
                * definition.xp.fadeMultiplier(victimId, level);

        if (payout > 0.0) {
            PlayerSkills.award(player, definition, payout);
        }
    }

    /**
     * Which skill a hit belongs to.
     *
     * <p>An arrow is credited to archery whatever is in hand, because the bow is not held at the
     * moment the arrow lands. It has to be an arrow, though. Anything else a player launches
     * lands the same way an arrow does - a splash potion, a snowball, an egg, a firework, the
     * primed TNT they lit - and crediting all of it to archery would have let a player level the
     * skill by throwing potions, which is not archery and is not a bow.
     *
     * <p>A thrown trident is excluded with them. It is built on the same class as an arrow, but
     * no bow is involved, and the vanilla arrows tag leaves it out for the same reason. There is
     * no trident skill, so a trident pays nothing.
     *
     * <p>Everything else follows the item in the main hand, matched on its registered name. Names
     * are used rather than item classes because recent versions describe a weapon with data
     * components instead of a class per weapon, so there is no SwordItem to test against.
     * Replacing this with the vanilla item tags is an open job, listed in the design document.
     */
    private Optional<SkillDefinition> skillForWeapon(ItemStack held, DamageSource source) {
        Entity projectile = source.getDirectEntity();
        if (projectile != source.getEntity()) {
            boolean shotArrow = projectile instanceof AbstractArrow
                    && !(projectile instanceof ThrownTrident);
            return shotArrow ? registry.get("archery") : Optional.empty();
        }

        String item = BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
        if (item.endsWith("_sword")) {
            return registry.get("swords");
        }
        if (item.endsWith("_axe")) {
            return registry.get("axes");
        }
        if (item.equals("mace")) {
            return registry.get("maces");
        }
        if (item.equals("bow") || item.equals("crossbow")) {
            return registry.get("archery");
        }
        return Optional.empty();
    }
}
