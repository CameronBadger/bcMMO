package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Archery: the arrow that killed something comes back.
 *
 * <p>It returns the arrow that was actually fired, taken from the arrow entity itself, so a
 * tipped or spectral arrow comes back as what it was rather than as a plain one.
 *
 * <p>An arrow fired from an Infinity bow is refused. The game marks such an arrow as one that
 * can never be picked up, because it was never spent; handing it back would be making arrows out
 * of nothing rather than recovering one, and it would also quietly make Infinity better, which
 * the design forbids.
 */
public final class ArrowRetrieval {
    private final SkillRegistry registry;

    public ArrowRetrieval(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onDeath(LivingEntity victim, DamageSource source) {
        if (victim.level().isClientSide()) {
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
            return;
        }

        SkillDefinition archery = registry.get("archery").orElse(null);
        if (archery == null) {
            return;
        }

        double percent = Perks.value(player, archery, "arrow_retrieval");
        boolean cascade = archery.perk("arrow_retrieval").map(p -> p.cascades()).orElse(false);
        int count = Perks.times(percent, cascade, player.getRandom());
        if (count <= 0) {
            return;
        }

        ItemStack recovered = arrow.getPickupItemStackOrigin().copy();
        if (recovered.isEmpty()) {
            return;
        }
        recovered.setCount(count);

        if (!player.addItem(recovered)) {
            Block.popResource(victim.level(), victim.blockPosition(), recovered);
        }
    }
}
