package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Mining, Blast Mining: lighting TNT from where it cannot reach you.
 *
 * <p>mcMMO's version of this perk is eight ranks of extra ore out of a blast. Every one of those
 * ranks is dropped here, because this server has more ore than it can spend; what it does not have
 * is a safe way to blast, and that is the whole perk as kept. Crouch, point a pickaxe at a block of
 * TNT up to the perk's reach away, right-click, and it lights.
 *
 * <p>The damage reduction is narrow on purpose. Blast Protection already softens explosions in
 * general, so softening them again would be a perk worth nothing; this only softens TNT that this
 * player lit themselves, which no enchantment distinguishes and which is exactly the accident the
 * perk is meant to survive.
 */
public final class BlastMining {
    private final SkillRegistry registry;

    public BlastMining(SkillRegistry registry) {
        this.registry = registry;
    }

    private Perk perk() {
        return registry.get("mining").flatMap(skill -> skill.perk("blast_mining")).orElse(null);
    }

    /**
     * A crouched right-click with a pickaxe: light distant TNT if that is what it was aimed at.
     *
     * <p>Crouching is what keeps this out of the way of Super Breaker, which is armed by the same
     * click standing up, and out of the way of everything else a pickaxe does.
     *
     * @return true when TNT was lit, so the caller knows not to treat the click as anything else
     */
    public boolean onUseItem(Player rawPlayer, InteractionHand hand) {
        if (!(rawPlayer instanceof ServerPlayer player) || hand != InteractionHand.MAIN_HAND) {
            return false;
        }
        if (!player.isShiftKeyDown() || !Perks.earns(player)) {
            return false;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }

        SkillDefinition mining = registry.get("mining").orElse(null);
        Perk perk = perk();
        if (mining == null || perk == null) {
            return false;
        }
        if (perk.isLocked(PlayerSkills.level(player, mining))) {
            return false;
        }

        String tool = perk.textOf("tool", "_pickaxe");
        String held = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).getPath();
        boolean rightTool = tool.startsWith("_") ? held.endsWith(tool) : held.equals(tool);
        if (!rightTool) {
            return false;
        }

        double reach = Perks.value(player, mining, "blast_mining");
        if (reach <= 0.0) {
            return false;
        }

        HitResult looking = player.pick(reach, 1.0f, false);
        if (!(looking instanceof BlockHitResult block)
                || looking.getType() != HitResult.Type.BLOCK) {
            return false;
        }

        BlockPos at = block.getBlockPos();
        BlockState state = level.getBlockState(at);
        if (state.getBlock() != Blocks.TNT) {
            return false;
        }

        // Exactly what flint and steel does to a block of TNT, in the order the game does it:
        // the primed entity first, then the block out from under it. Priming plays the fuse and
        // fires the game event itself, so anything listening for a lit fuse still hears one.
        if (!TntBlock.prime(level, at, player, player.getMainHandItem())) {
            return false;
        }
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 11);

        double away = Math.sqrt(player.distanceToSqr(at.getX() + 0.5, at.getY(), at.getZ() + 0.5));
        Feedback.blastLit(player);
        PerkLog.note(player, "Blast Mining lit TNT " + Math.round(away) + " blocks away");
        return true;
    }

    /**
     * Softens an explosion from this player's own TNT.
     *
     * <p>The game will let a mod refuse a hit but not shrink one, so this refuses it and books the
     * part that should still land a tick later, which is the same trick Roll and Dodge use.
     *
     * @return false to refuse the hit, which is what the game's event asks for
     */
    public boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (amount <= 0.0f || DeferredDamage.isApplying()) {
            return true;
        }
        if (!(entity instanceof ServerPlayer player) || !Perks.earns(player)) {
            return true;
        }
        if (!source.is(DamageTypeTags.IS_EXPLOSION) || !ownTnt(source, player)) {
            return true;
        }

        SkillDefinition mining = registry.get("mining").orElse(null);
        Perk perk = perk();
        if (mining == null || perk == null
                || perk.isLocked(PlayerSkills.level(player, mining))) {
            return true;
        }

        double percent = perk.extra("own_blast_damage_reduction_percent", 0.0);
        if (percent <= 0.0) {
            return true;
        }

        float left = (float) (amount * (1.0 - Math.min(percent, 100.0) / 100.0));
        PerkLog.note(player, "Blast Mining softened your own charge from "
                + PerkLog.amount(amount) + " to " + PerkLog.amount(left));
        Feedback.blastShrugged(player);
        if (left <= 0.0f) {
            return false;
        }
        DeferredDamage.queue(player, source, left, player);
        return false;
    }

    /** True when the thing that went off is TNT this player lit. */
    private static boolean ownTnt(DamageSource source, ServerPlayer player) {
        Entity direct = source.getDirectEntity();
        if (!(direct instanceof PrimedTnt tnt)) {
            return false;
        }
        LivingEntity owner = tnt.getOwner();
        return owner != null && owner.getUUID().equals(player.getUUID());
    }
}
