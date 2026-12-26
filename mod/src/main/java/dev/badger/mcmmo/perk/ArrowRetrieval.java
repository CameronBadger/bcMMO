package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * Archery: an arrow that hits something comes back.
 *
 * <p>Any hit that actually lands pays, not only the hit that kills. Vanilla destroys an arrow
 * the moment it strikes a living target, so there is nothing to walk over and pick up; without
 * this the arrows spent on anything that survives are simply gone.
 *
 * <p>It returns the arrow that was actually fired, taken from the arrow entity itself, so a
 * tipped or spectral arrow comes back as what it was rather than as a plain one.
 *
 * <p>One arrow gets one roll. A piercing arrow passes through several targets and reports a hit
 * on each, so the arrow is marked as spent the first time it is rolled for. The mark used is the
 * game's own "this arrow can never be picked up" flag, which also means an arrow that somehow
 * survives its flight cannot be recovered twice.
 *
 * <p>An arrow fired from an Infinity bow is refused, because it carries that same flag from the
 * start. It was never spent, so handing one back would be making arrows out of nothing rather
 * than recovering one, and it would quietly make Infinity better, which the design forbids.
 */
public final class ArrowRetrieval {
    private final SkillRegistry registry;

    public ArrowRetrieval(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onDamage(LivingEntity victim, DamageSource source, float damageTaken) {
        if (victim.level().isClientSide() || damageTaken <= 0.0f) {
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer player) || !Perks.earns(player)) {
            return;
        }
        if (!(source.getDirectEntity() instanceof AbstractArrow arrow)
                || arrow instanceof ThrownTrident) {
            return;
        }
        if (arrow.pickup != AbstractArrow.Pickup.ALLOWED) {
            PerkLog.note(player, "Arrow Retrieval: that arrow was never spent, nothing to return");
            return;
        }

        SkillDefinition archery = registry.get("archery").orElse(null);
        if (archery == null) {
            return;
        }

        // Spend the arrow's one roll now, whatever the roll turns out to be, so a piercing shot
        // through five mobs is still one arrow and one chance at getting it back.
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;

        double percent = Perks.value(player, archery, "arrow_retrieval");
        boolean cascade = archery.perk("arrow_retrieval").map(p -> p.cascades()).orElse(false);
        int count = Perks.times(percent, cascade, player.getRandom());
        if (count <= 0) {
            PerkLog.note(player, "Arrow Retrieval " + PerkLog.chance(percent) + " no");
            return;
        }

        ItemStack recovered = arrow.getPickupItemStackOrigin().copy();
        if (recovered.isEmpty()) {
            // The arrow could not say what it was, so hand back the ordinary kind rather than
            // nothing at all. An arrow that struck something was certainly spent.
            recovered = new ItemStack(Items.ARROW);
        }
        recovered.setCount(count);

        Feedback.arrowBack(player);
        boolean taken = player.addItem(recovered);
        if (!taken) {
            // At the player's feet, never at the target. The thing that was hit may be across a
            // ravine, in lava, or thirty blocks up, and an arrow left there is an arrow lost.
            //
            // This is the case that looks exactly like the perk failing on the last arrow: while
            // there are arrows left in the pack the returned one merges into that stack, so a
            // full inventory never comes into it. Fire the last one and there is no stack to
            // merge into, so a full pack means the arrow needs a free slot it cannot get.
            Block.popResource(player.level(), player.blockPosition(), recovered);
        }
        PerkLog.note(player, "Arrow Retrieval " + PerkLog.chance(percent) + " returned " + count
                + (taken ? " to the pack" : " at your feet, pack was full"));
    }
}
