package dev.badger.bcmmo;

import dev.badger.bcmmo.command.SkillCommands;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.data.TreasureTable;
import dev.badger.bcmmo.hud.ProgressHud;
import dev.badger.bcmmo.perk.AbilityEngine;
import dev.badger.bcmmo.perk.AnvilWork;
import dev.badger.bcmmo.perk.ArrowRetrieval;
import dev.badger.bcmmo.perk.BlastMining;
import dev.badger.bcmmo.perk.Brewers;
import dev.badger.bcmmo.perk.DefencePerks;
import dev.badger.bcmmo.perk.DeferredDamage;
import dev.badger.bcmmo.perk.DoubleDrops;
import dev.badger.bcmmo.perk.FarmersDiet;
import dev.badger.bcmmo.perk.ForgingPerks;
import dev.badger.bcmmo.perk.IceFishing;
import dev.badger.bcmmo.perk.Injected;
import dev.badger.bcmmo.perk.GreenTerra;
import dev.badger.bcmmo.perk.GroundPound;
import dev.badger.bcmmo.perk.HasteBurst;
import dev.badger.bcmmo.perk.EffectPerks;
import dev.badger.bcmmo.perk.HitPerks;
import dev.badger.bcmmo.perk.Lifesteal;
import dev.badger.bcmmo.perk.PerkLog;
import dev.badger.bcmmo.perk.PotionPerks;
import dev.badger.bcmmo.perk.Prospector;
import dev.badger.bcmmo.perk.Replanting;
import dev.badger.bcmmo.perk.RowHarvest;
import dev.badger.bcmmo.perk.Recall;
import dev.badger.bcmmo.perk.Sever;
import dev.badger.bcmmo.perk.Shake;
import dev.badger.bcmmo.perk.SpawnerPickup;
import dev.badger.bcmmo.perk.Spoils;
import dev.badger.bcmmo.perk.SplashStrikes;
import dev.badger.bcmmo.perk.StoneFist;
import dev.badger.bcmmo.perk.Tailings;
import dev.badger.bcmmo.perk.TimberHaul;
import dev.badger.bcmmo.perk.Treasure;
import dev.badger.bcmmo.perk.TreeFeller;
import dev.badger.bcmmo.perk.VeinMiner;
import dev.badger.bcmmo.player.PlayerSkills;
import dev.badger.bcmmo.xp.AcrobaticsXp;
import dev.badger.bcmmo.xp.ActionXp;
import dev.badger.bcmmo.xp.AlchemyXp;
import dev.badger.bcmmo.xp.BlockBreakXp;
import dev.badger.bcmmo.xp.CombatXp;
import dev.badger.bcmmo.xp.Earned;
import dev.badger.bcmmo.xp.FishingXp;
import dev.badger.bcmmo.xp.LethalBlow;
import dev.badger.bcmmo.xp.PlacedBlocks;
import dev.badger.bcmmo.xp.SmithingXp;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.BlockEvents;
import net.fabricmc.fabric.api.event.player.ItemEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Start-up for the server-side skill system.
 *
 * <p>The twelve skill files are the single source of truth. They are read once here, and every
 * number the mod uses afterwards comes from them, so retuning the design never means touching
 * this code.
 */
public final class BcmmoFabric implements ModInitializer {
    public static final String MOD_ID = "bcmmo";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * The namespace every saved value of this mod is filed under.
     *
     * <p><b>It still reads mcmmo_fabric, and it must.</b> The mod was renamed to bcMMO on
     * 1 January 2027, but this string is written into player files and chunk data, so changing it
     * would not rename anybody's saved levels - it would hide them, and every player would log in
     * at zero. A cosmetic rename is not worth a wipe.
     */
    public static final String DATA_NAMESPACE = "mcmmo_fabric";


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
        Tailings.register();
        PlacedBlocks.register();

        LOGGER.info("Loaded {} skills.", registry.ids().size());
        for (SkillDefinition skill : registry.all()) {
            LOGGER.info("  {} \u2014 level 1000 after {} hours of focused play, rate {} ({})",
                    skill.displayName,
                    Math.round(1000 * skill.xp.base / skill.xp.estimatedXpPerHour),
                    Math.round(skill.xp.estimatedXpPerHour),
                    skill.xp.rateBasis);
        }
        BlockBreakXp blockBreak = new BlockBreakXp(registry);
        CombatXp combat = new CombatXp(registry);

        // The four skills that earn from doing rather than from breaking or fighting. They all
        // pay through one place, so a payout is a figure in the data and never a figure here.
        ActionXp actions = new ActionXp(registry);
        AcrobaticsXp acrobaticsXp = new AcrobaticsXp(actions);
        // Brewing, fishing and the anvil are reached by injecting into the game's own code, which
        // cannot be handed anything, so those three are installed where that code can find them.
        Earned.install(new AlchemyXp(actions), new FishingXp(registry, actions),
                new SmithingXp(actions));

        DoubleDrops doubleDrops = new DoubleDrops(registry);
        Lifesteal lifesteal = new Lifesteal(registry);
        ArrowRetrieval arrowRetrieval = new ArrowRetrieval(registry);
        HitPerks hitPerks = new HitPerks(registry);
        DefencePerks defencePerks = new DefencePerks(registry, acrobaticsXp);
        EffectPerks effectPerks = new EffectPerks(registry);
        VeinMiner veinMiner = new VeinMiner(registry, blockBreak);
        Sever sever = new Sever(registry);
        GroundPound groundPound = new GroundPound(registry);
        Recall recall = new Recall(registry);
        FarmersDiet farmersDiet = new FarmersDiet(registry);
        StoneFist stoneFist = new StoneFist(registry);
        Prospector prospector = new Prospector(registry);
        Spoils spoils = new Spoils(registry);
        SpawnerPickup spawnerPickup = new SpawnerPickup(registry);
        Replanting replanting = new Replanting(registry);
        RowHarvest rowHarvest = new RowHarvest(registry, blockBreak, replanting);
        TimberHaul timberHaul = new TimberHaul(registry);
        Tailings tailings = new Tailings(registry);
        BlastMining blastMining = new BlastMining(registry);

        // The one treasure table, read once and shared by the two perks that roll on it.
        TreasureTable treasureTable = TreasureTable.loadFromResources();
        LOGGER.info("Treasure table: {} tiers.", treasureTable.tiers().size());
        Treasure treasure = new Treasure(registry, treasureTable);

        // The crafting grid, the furnace, the bobber and the brewing stand are all reached by
        // injection, which cannot be handed anything, so they get the same kind of handover.
        Injected.install(new ForgingPerks(registry), treasure, new IceFishing(registry),
                new PotionPerks(registry), new AnvilWork(registry), tailings,
                new Shake(registry));

        // All six active abilities share one engine for arming, the window and the cooldown.
        // Only what happens during the window differs, which is what each class below holds.
        AbilityEngine abilities = new AbilityEngine(registry);
        HasteBurst superBreaker = new HasteBurst(registry, abilities, "mining");
        HasteBurst gigaDrillBreaker = new HasteBurst(registry, abilities, "excavation");
        TreeFeller treeFeller = new TreeFeller(registry, abilities, blockBreak);
        GreenTerra greenTerra = new GreenTerra(registry, abilities);
        SplashStrikes serratedStrikes = new SplashStrikes(registry, abilities, "swords");
        SplashStrikes skullSplitter = new SplashStrikes(registry, abilities, "axes");

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            // Read once. A placement record is spent when it is read, so experience and the
            // perks have to be given the same answer rather than each asking for themselves.
            boolean wasPlaced = PlacedBlocks.consume(level, pos);
            blockBreak.onBlockBroken(level, player, pos, state, wasPlaced);
            if (level instanceof ServerLevel serverLevel
                    && player instanceof ServerPlayer serverPlayer) {
                doubleDrops.onBlockBroken(
                        serverLevel, serverPlayer, pos, state, blockEntity, wasPlaced);
                effectPerks.onLogBroken(serverPlayer, state);
                stoneFist.onBlockBroken(serverLevel, serverPlayer, pos, state, blockEntity);
                prospector.onBlockBroken(serverLevel, serverPlayer, pos, state);
                spawnerPickup.onBlockBroken(serverLevel, serverPlayer, pos, state, blockEntity);
                treasure.dug(serverLevel, serverPlayer, pos, state);
                replanting.harvested(serverLevel, serverPlayer, pos, state);
                greenTerra.onBlockBroken(
                        serverLevel, serverPlayer, pos, state, blockEntity, wasPlaced);
                superBreaker.onBlockBroken(serverPlayer);
                gigaDrillBreaker.onBlockBroken(serverPlayer);
                // Last, because these break further blocks of their own and each of those has to
                // be paid for after the block that started it. Only one of the two can match a
                // given block, since no block is both an ore and a log.
                veinMiner.onBlockBroken(serverLevel, serverPlayer, pos, state, wasPlaced);
                rowHarvest.onBlockBroken(serverLevel, serverPlayer, pos, state, wasPlaced);
                if (treeFeller.onBlockBroken(serverLevel, serverPlayer, pos, state, wasPlaced)
                        > 0) {
                    // Only once a tree has actually come down. Hauling first, so that the sapling
                    // going back in is not swept up with the logs it replaces.
                    timberHaul.treeFelled(serverLevel, serverPlayer, pos);
                    replanting.treeFelled(serverLevel, serverPlayer, pos, state);
                }
            }
        });

        // Everything that happens when a player lands a hit, in one place, because a killing blow
        // has to be paid for exactly as an ordinary one is and there must be no chance of the two
        // paths drifting apart.
        HitHandler landedHit = (entity, source, damageTaken) -> {
            combat.onDamage(entity, source, damageTaken);
            lifesteal.onDamage(entity, source, damageTaken);
            hitPerks.onDamage(entity, source, damageTaken);
            arrowRetrieval.onDamage(entity, source, damageTaken);
            groundPound.onDamage(entity, source, damageTaken);
            serratedStrikes.onDamage(entity, source, damageTaken);
            skullSplitter.onDamage(entity, source, damageTaken);
        };

        ServerLivingEntityEvents.AFTER_DAMAGE.register(
                (entity, source, baseDamageTaken, damageTaken, blocked) -> {
                    landedHit.onHit(entity, source, damageTaken);
                    // Acrobatics earns from damage received rather than dealt, so it reads the
                    // same event from the other side.
                    acrobaticsXp.onDamage(entity, source, damageTaken);
                });

        // Note what each victim has left, just before the hit is worked out. The game fires no
        // hit event for a blow that kills, so this is the only way to know afterwards what the
        // last blow actually took.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            LethalBlow.remember(entity);
            return true;
        });

        // Before the acrobatics listener, so a charge of your own is softened by the perk
        // that is about it rather than rolled against a dodge.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(blastMining::allowDamage);

        ServerLivingEntityEvents.ALLOW_DAMAGE.register(defencePerks::allowDamage);

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            sever.onDeath(entity, source);
            spoils.onDeath(entity, source);
            // The hit that killed it, paid for at last. Zero when there is nothing recorded,
            // which every handler already treats as nothing to do.
            landedHit.onHit(entity, source, LethalBlow.take(entity));
        });

        // Right-clicking at nothing in particular is how every active ability is armed. The game
        // hands a mod the same event whether a block was clicked or not, so the engine traces the
        // player's line of sight itself; this only passes the click along. An axe arms both Tree
        // Feller and Skull Splitter, and whichever the player does first takes it.
        ItemEvents.USE.register((level, player, hand) -> {
            if (!level.isClientSide()) {
                // Crouched, and aimed at a charge: that click lights TNT and is not an arming
                // click, so nothing else is offered it.
                if (!blastMining.onUseItem(player, hand)) {
                    abilities.onUseItem(player, hand);
                }
            }
            return null;
        });

        // Damage a perk has booked arrives here, a tick after the blow it belongs to, and
        // the walking-speed check runs in the same pass.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            DeferredDamage.tick(server);
            effectPerks.tick(server);
            abilities.tick(server);
            groundPound.tick(server);
            recall.tick(server);
            farmersDiet.tick(server);
            spoils.tick(server);
            // Last, so that the hit readout can say what the booked damage actually did.
            PerkLog.tick(server);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            hitPerks.forget(handler.getPlayer().getUUID());
            abilities.forget(handler.getPlayer().getUUID());
            groundPound.forget(handler.getPlayer().getUUID());
            PerkLog.forget(handler.getPlayer().getUUID());
            Tailings.forget(handler.getPlayer().getUUID());
        });

        // Placed blocks are no longer recorded here. This handler used to mark wherever a
        // player aimed a block item and hope one went in; a click that placed nothing still left
        // a mark, and breaking that spot later paid nothing for no visible reason. The mark is now
        // written from inside the game's own placement code, which already knows whether it
        // worked: see BlockItemMixin.
        BlockEvents.USE_ITEM_ON.register((stack, state, level, pos, player, hand, hit) -> {
            if (level.isClientSide()) {
                return null;
            }
            // Catalysis needs a player, and a brewing stand remembers nobody, so the last person
            // to open one is recorded here and that is whose Alchemy level applies.
            if (state.getBlock() == Blocks.BREWING_STAND && player instanceof ServerPlayer brewer) {
                Brewers.opened(level, pos, brewer);
            }
            // Green Terra turns dirt back into grass with a hoe, which has to beat the hoe's own
            // tilling, so it answers the click rather than letting it fall through.
            return greenTerra.onUseOnBlock(stack, state, level, pos, player);
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Brewers.clearAll();
            LethalBlow.clearAll();
            AcrobaticsXp.clearAll();
            ActionXp.clearAll();
            DefencePerks.clearAll();
            Prospector.clearAll();
            spoils.clearAll();
            Tailings.clearAll();
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
                SkillCommands.register(dispatcher, registry, tailings));
    }

    /**
     * One landed hit, however it arrived.
     *
     * <p>Named so that the ordinary hit path and the killing-blow path cannot be given different
     * work by accident: there is one list of things a hit does, and both call it.
     */
    @FunctionalInterface
    private interface HitHandler {
        void onHit(LivingEntity victim, DamageSource source, float damageTaken);
    }
}
