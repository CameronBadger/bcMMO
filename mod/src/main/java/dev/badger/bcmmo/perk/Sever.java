package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/**
 * Swords, Sever: a chance for a mob to drop its own head.
 *
 * <p>The heads themselves are not this mod's. They come from the More Mob Heads datapack, which
 * gives nearly every mob a player head carrying that mob's texture, and drops it on a one-percent
 * roll when a player lands the kill. This perk does not touch that datapack's loot tables, which
 * the design forbids for good reason: a mod that rewrites another pack's tables breaks the moment
 * either is updated.
 *
 * <p>Instead it rolls its own chance from the skill file, and when that chance comes up it asks the
 * datapack's own table for the head. The table carries the datapack's one-percent condition inside
 * it and there is no way to ask it to skip that without editing it, so the table is rolled until it
 * yields, up to a firm cap. The result is the datapack's exact item, with its texture, its name,
 * its note-block sound and its per-variant versions, none of which is copied into this mod.
 *
 * <p>Five mobs are excluded in the data: the ones that already drop a head to a charged creeper.
 * Making those more common would duplicate a route the game already has, which the design forbids.
 */
public final class Sever {
    /**
     * How many times the datapack's table may be asked before giving up.
     *
     * <p>Its own chance is one in a hundred, so a few hundred attempts is all but certain while
     * still being a bounded loop rather than a wait. Each attempt is a handful of comparisons.
     */
    private static final int ATTEMPTS = 400;

    private final SkillRegistry registry;

    public Sever(SkillRegistry registry) {
        this.registry = registry;
    }

    public void onDeath(LivingEntity victim, DamageSource source) {
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer player) || !Perks.earns(player)) {
            return;
        }
        if (victim instanceof ServerPlayer) {
            return;
        }

        String held = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).getPath();
        if (!held.endsWith("_sword")) {
            return;
        }

        SkillDefinition swords = registry.get("swords").orElse(null);
        if (swords == null) {
            return;
        }
        Perk perk = swords.perk("sever").orElse(null);
        if (perk == null) {
            return;
        }

        String victimId = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        if (perk.excludes.contains(victimId)) {
            return;
        }

        double percent = Perks.value(player, swords, "sever");
        if (Perks.times(percent, perk.cascades(), player.getRandom()) <= 0) {
            PerkLog.note(player, "Sever " + PerkLog.chance(percent) + " no");
            return;
        }

        ItemStack head = headFor(level, player, victim, source);
        if (head == null || head.isEmpty()) {
            PerkLog.note(player, "Sever hit, but no head table for " + victimId);
            return;
        }

        PerkLog.note(player, "Sever " + PerkLog.chance(percent) + " dropped "
                + head.getHoverName().getString());
        Block.popResource(level, victim.blockPosition(), head);
        Feedback.headTaken(player);
    }

    /**
     * Asks the datapack for this mob's head.
     *
     * <p>Returns null when the datapack is not installed, which is the normal case on a server
     * without it: the perk then quietly does nothing rather than inventing an item of its own.
     */
    private static ItemStack headFor(ServerLevel level, ServerPlayer player, LivingEntity victim,
                                     DamageSource source) {
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.fromNamespaceAndPath("more_mob_heads", "entities/" + id.getPath()));

        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        if (table == LootTable.EMPTY) {
            return null;
        }

        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, victim)
                .withParameter(LootContextParams.ORIGIN, victim.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, source.getEntity())
                .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY,
                        source.getDirectEntity())
                .withOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                .create(LootContextParamSets.ENTITY);

        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            List<ItemStack> rolled = table.getRandomItems(params);
            for (ItemStack stack : rolled) {
                if (!stack.isEmpty()) {
                    return stack;
                }
            }
        }
        return null;
    }
}
