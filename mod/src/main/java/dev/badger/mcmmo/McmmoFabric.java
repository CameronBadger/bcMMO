package dev.badger.mcmmo;

import dev.badger.mcmmo.command.SkillCommands;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.hud.ProgressHud;
import dev.badger.mcmmo.player.PlayerSkills;
import dev.badger.mcmmo.xp.BlockBreakXp;
import dev.badger.mcmmo.xp.CombatXp;
import dev.badger.mcmmo.xp.PlacedBlocks;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.BlockEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Start-up for the server-side skill system.
 *
 * <p>The twelve skill files are the single source of truth. They are read once here, and every
 * number the mod uses afterwards comes from them, so retuning the design never means touching
 * this code.
 */
public final class McmmoFabric implements ModInitializer {
    public static final String MOD_ID = "mcmmo_fabric";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static SkillRegistry registry;

    public static SkillRegistry registry() {
        if (registry == null) {
            throw new IllegalStateException("the skill registry has not loaded yet");
        }
        return registry;
    }

    @Override
    public void onInitialize() {
        registry = SkillRegistry.loadFromResources();
        PlayerSkills.register();
        ProgressHud.register();

        LOGGER.info("Loaded {} skills.", registry.ids().size());
        for (SkillDefinition skill : registry.all()) {
            LOGGER.info("  {} \u2014 level 1000 after {} hours of focused play, rate {} ({})",
                    skill.displayName,
                    Math.round(1000 * skill.xp.base / skill.xp.estimatedXpPerHour),
                    Math.round(skill.xp.estimatedXpPerHour),
                    skill.xp.rateBasis);
        }
        LOGGER.warn("Placed-block tracking is in-memory only, so a restart forgets it. "
                + "Until that is persisted, 'natural blocks only' is softer than the design asks.");

        BlockBreakXp blockBreak = new BlockBreakXp(registry);
        CombatXp combat = new CombatXp(registry);

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) ->
                blockBreak.onBlockBroken(level, player, pos, state));

        ServerLivingEntityEvents.AFTER_DAMAGE.register(
                (entity, source, baseDamageTaken, damageTaken, blocked) ->
                        combat.onDamage(entity, source, damageTaken));

        // Marks where a player aimed a block item, so that breaking your own wall earns nothing.
        // A block normally goes against the face that was clicked, but when the clicked block is
        // one a block replaces outright - grass, a fern, snow, water - it goes where that block
        // already is. Marking the wrong one of those two would quietly let a player farm their
        // own blocks, so the aimed block decides which spot is marked.
        BlockEvents.USE_ITEM_ON.register((stack, state, level, pos, player, hand, hit) -> {
            if (!level.isClientSide() && stack.getItem() instanceof BlockItem) {
                BlockPos placedAt = state.canBeReplaced() ? pos : pos.relative(hit.getDirection());
                PlacedBlocks.mark(level, placedAt);
            }
            return null;
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PlacedBlocks.clearAll());

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
                SkillCommands.register(dispatcher, registry));
    }
}
