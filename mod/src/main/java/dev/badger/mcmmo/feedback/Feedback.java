package dev.badger.mcmmo.feedback;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Every sound and particle the mod makes, in one place.
 *
 * <p>The rule is that nothing a perk does happens silently. A perk the player cannot perceive is
 * indistinguishable from a perk that is broken, and the whole point of these is that they make
 * the levels feel like they bought something.
 *
 * <p>Every sound here is one the game already ships, used close to what it already means: the
 * missed-swing sound for a blow turned aside, the item-pickup sound for something returned to the
 * pack, a beacon powering up for an ability armed. Inventing new ones would mean teaching players
 * a second vocabulary for mechanics they already understand.
 *
 * <p>With one exception, learned in play: a cue that fires <em>during a hit</em> must not be a
 * sound the game itself plays during a hit. The first attempt gave Critical Strikes the vanilla
 * critical sound and Momentum the vanilla weak-attack sound, and neither could be heard, because
 * each was competing with the identical sound the game had just played. They now use impacts
 * nothing else makes mid-fight.
 *
 * <p>That rule had a second part, and play disproved it. Perks firing on every blow were made a
 * third of the volume of the rest, so they would sit under the game's own hit sound rather than
 * over it. Under it turned out to mean inaudible. Momentum is now at full volume and sounds only
 * while the streak is actually climbing, which is four blows and then quiet, rather than a
 * permanent whisper on every swing.
 */
public final class Feedback {
    private Feedback() {
    }

    // ---- The cues, named for what happened rather than for the sound they use ----

    /** A level was reached: a short bright ping, because levels arrive often. */
    public static void levelReached(ServerPlayer player) {
        sound(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.5f);
    }

    /** Something new became available: the game's own "that unlocked" fanfare. */
    public static void unlocked(ServerPlayer player) {
        sound(player, SoundEvents.PLAYER_LEVELUP, 1.0f, 1.0f);
    }

    /**
     * Axes, Critical Strikes: the hit landed twice over.
     *
     * <p>A trident landing, pitched up. Nothing in melee makes this sound, which is the point: the
     * vanilla critical sound was tried first and vanished under the game's own hit.
     */
    public static void criticalHit(Entity victim) {
        sound(victim, SoundEvents.TRIDENT_HIT, 1.2f, 1.3f);
        particles(victim, ParticleTypes.CRIT, 14, 0.3);
    }

    /**
     * Swords, Finisher: a tone that falls away, which is what something being switched off
     * sounds like in this game.
     *
     * <p>The first attempt reused the trident impact that Critical Strikes uses, merely pitched
     * down. Two perks sharing one sound at two pitches is not two cues, and in play it was heard
     * as neither, so Finisher now has a sound of its own that melee never makes.
     */
    public static void finished(Entity victim) {
        sound(victim, SoundEvents.BEACON_DEACTIVATE, 1.4f, 1.2f);
        particles(victim, ParticleTypes.ENCHANTED_HIT, 24, 0.4);
    }

    /**
     * Swords, Momentum: quiet on every hit, with the pitch climbing as the streak builds.
     *
     * <p>Momentum adds to every blow, so this is deliberately a third of the volume of the perks
     * that fire sometimes. The rising pitch is the information: a player can hear the streak
     * building without a word on screen, and hear it reset when they are hit.
     */
    public static void momentumBuilding(ServerPlayer player, int streak, int fullStreak) {
        float pitch = 0.8f + 0.15f * Math.min(streak, fullStreak);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, pitch);
        particles(player, ParticleTypes.CRIT, 4, 0.05);
    }

    /** Swords, Momentum at full strength: a bell, once, so the top of the climb is unmistakable. */
    public static void momentumFull(ServerPlayer player) {
        sound(player, SoundEvents.BELL_BLOCK, 1.0f, 1.6f);
        particles(player, ParticleTypes.CRIT, 16, 0.1);
    }

    /**
     * Axes, Disarm: a metal clang and a sweep.
     *
     * <p>An anvil landing, pitched up until it is a clink rather than a crash. The first attempt
     * used the sound of an item lifted out of a frame, which is far too quiet to hear in a fight.
     */
    public static void disarmed(Entity victim) {
        sound(victim, SoundEvents.ANVIL_LAND, 0.6f, 1.5f);
        particles(victim, ParticleTypes.SWEEP_ATTACK, 1, 0.0);
    }

    /** Maces, Crush: a quiet thud under every mace blow, for the same reason as Momentum. */
    public static void crushed(Entity victim) {
        sound(victim, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.35f, 0.8f);
    }

    /** Maces, Cripple: something sticky, which is what slowness sounds like in this game. */
    public static void crippled(Entity victim) {
        sound(victim, SoundEvents.HONEY_BLOCK_SLIDE, 0.7f, 0.8f);
        particles(victim, ParticleTypes.ITEM_SLIME, 8, 0.05);
    }

    /**
     * Swords, Lifesteal: the sound of drinking, and hearts.
     *
     * <p>A bottle being filled, tried first, is almost silent in a fight. Drinking is the sound
     * the game already uses for health arriving from somewhere, which is exactly what this is.
     */
    public static void healed(ServerPlayer player) {
        sound(player, SoundEvents.GENERIC_DRINK.value(), 1.0f, 1.4f);
        particles(player, ParticleTypes.HEART, 8, 0.05);
    }

    /** Archery, Arrow Retrieval: the item-pickup sound, pitched up. */
    public static void arrowBack(ServerPlayer player) {
        sound(player, SoundEvents.ITEM_PICKUP, 0.6f, 1.4f);
    }

    /**
     * Herbalism, Double Drops: a bright chime at the block, and the bone-meal sparkle.
     *
     * <p>The same chime Momentum climbs through. They share it deliberately: one happens with a
     * sword in hand and the other while breaking crops, so they never sound in the same minute,
     * and a smaller vocabulary is easier to learn than a larger one.
     */
    public static void extraDrop(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.5f, 1.4f);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.0);
    }

    /**
     * Mining, Vein Miner: a tumble of blocks, pitched by how much came out.
     *
     * <p>The pitch falls as the vein grows, so a big vein sounds heavier than a small one without
     * needing a second sound for it.
     */
    public static void veinTaken(ServerPlayer player, int blocks) {
        float pitch = 1.3f - 0.015f * Math.min(blocks, 32);
        sound(player, SoundEvents.BUNDLE_DROP_CONTENTS, 0.8f, pitch);
    }

    /** Swords, Sever: a trophy came off, so something with a bit of ceremony. */
    public static void headTaken(ServerPlayer player) {
        sound(player, SoundEvents.BELL_RESONATE, 0.5f, 1.2f);
        particles(player, ParticleTypes.HAPPY_VILLAGER, 8, 0.05);
    }

    /**
     * Maces, Ground Pound: the game's own heavy mace smash, pitched down as the radius grows.
     *
     * <p>This is the one place a vanilla sound is reused for almost exactly its own job, which is
     * why it is the right one: the player already associates it with a slam landing.
     */
    public static void shockwave(Entity centre, double radius) {
        float pitch = (float) Math.max(0.6, 1.1 - radius * 0.05);
        sound(centre, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.0f, pitch);
        particles(centre, ParticleTypes.CLOUD, (int) Math.min(40, radius * 6), 0.2);
    }

    /** Herbalism, Farmer's Diet: the sound the game already makes for a meal that landed well. */
    public static void wellFed(ServerPlayer player) {
        sound(player, SoundEvents.PLAYER_BURP, 0.6f, 1.1f);
    }

    /** Woodcutting, Rhythm: played when the haste is new, not on every log it refreshes. */
    public static void hasteGranted(ServerPlayer player) {
        sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.5f, 1.2f);
    }

    /** Acrobatics, Trailblazer: played when the speed is new, not on every tick of path. */
    public static void speedGranted(ServerPlayer player) {
        sound(player, SoundEvents.BEACON_POWER_SELECT, 0.4f, 1.6f);
    }

    /** Acrobatics, Dodge and Roll: the game's own sound for a blow that did nothing. */
    public static void turnedAside(ServerPlayer player, boolean dodged) {
        sound(player, SoundEvents.PLAYER_ATTACK_NODAMAGE,
                dodged ? 1.0f : 0.8f, dodged ? 1.2f : 0.8f);
        particles(player, ParticleTypes.CLOUD, dodged ? 10 : 12, 0.05);
    }

    /** Mining, Stone Fist: a grinding scrape, because a hand is not a tool. */
    public static void shaped(ServerPlayer player) {
        sound(player, SoundEvents.GRINDSTONE_USE, 0.6f, 1.4f);
    }

    /** Mining, Prospector: the sound of something sniffing out what is buried. */
    public static void prospected(ServerPlayer player) {
        sound(player, SoundEvents.SNIFFER_SCENTING, 0.6f, 1.4f);
    }

    /**
     * Archery, Spoils: the pickup sound dropped low.
     *
     * <p>Low on purpose. Arrow Retrieval uses the same sound pitched up, and both belong to
     * archery, so the pitch is the only thing telling a player which of the two just happened.
     */
    public static void spoilsTaken(ServerPlayer player) {
        sound(player, SoundEvents.ITEM_PICKUP, 0.9f, 0.7f);
        particles(player, ParticleTypes.HAPPY_VILLAGER, 6, 0.05);
    }

    /** Smithing, the Forging perks: an enchantment settling onto a piece straight off the grid. */
    public static void forged(ServerPlayer player) {
        sound(player, SoundEvents.ENCHANTMENT_TABLE_USE, 0.9f, 1.3f);
        particles(player, ParticleTypes.ENCHANTED_HIT, 12, 0.1);
    }

    /** Axes, Greater Impact: the mace's own air smash, which nothing in an axe fight makes. */
    public static void launched(Entity victim) {
        sound(victim, SoundEvents.MACE_SMASH_AIR, 1.2f, 1.1f);
        particles(victim, ParticleTypes.CLOUD, 12, 0.2);
    }

    /** Herbalism and Woodcutting, Green Thumb and Forester: something went back in the ground. */
    public static void replanted(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.6f, 1.2f);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.0);
    }

    /** Woodcutting, Timber Haul: a stack arriving in the pack rather than on the ground. */
    public static void hauled(ServerPlayer player, int stacks) {
        float pitch = 1.2f - 0.01f * Math.min(stacks, 40);
        sound(player, SoundEvents.BUNDLE_INSERT, 0.9f, pitch);
    }

    /**
     * Mining, Silk Touch II: a spawner came out of the ground.
     *
     * <p>The trial spawner's own waking-up sound, which is the only thing in the game that sounds
     * like a spawner being interfered with, and which nothing else here uses.
     */
    public static void spawnerTaken(ServerPlayer player) {
        sound(player, SoundEvents.TRIAL_SPAWNER_OMINOUS_ACTIVATE, 1.0f, 1.0f);
        particles(player, ParticleTypes.ENCHANTED_HIT, 20, 0.2);
    }

    /** Fishing, Ice Fishing: ice turning to water, which is a hiss in this game. */
    public static void iceMelted(ServerPlayer player) {
        sound(player, SoundEvents.FIRE_EXTINGUISH, 0.8f, 1.4f);
    }

    /** Alchemy, Longer Fuse: the brewing stand's own finish, pitched up. */
    public static void brewStretched(ServerPlayer player) {
        sound(player, SoundEvents.BREWING_STAND_BREW, 1.0f, 1.4f);
    }

    /** Smithing, Understanding the Art: a light tink as the extra experience lands. */
    public static void wellSmelted(ServerPlayer player) {
        sound(player, SoundEvents.ANVIL_USE, 0.4f, 1.8f);
    }

    /** Smithing, Forging Mastery: rare enough to deserve something that happens nowhere else. */
    public static void mastered(ServerPlayer player) {
        sound(player, SoundEvents.END_PORTAL_FRAME_FILL, 1.0f, 1.2f);
        particles(player, ParticleTypes.ENCHANTED_HIT, 24, 0.2);
    }

    /**
     * Excavation and Fishing: a find off the treasure table.
     *
     * <p>Two sounds, not one. A relic or a trophy gets the vault opening, which is the game's own
     * sound for something worth having; everything else gets the quiet click of an item going into
     * a frame, because most of the table is junk and junk should sound like junk.
     */
    public static void treasureFound(ServerPlayer player, boolean rare) {
        if (rare) {
            sound(player, SoundEvents.VAULT_OPEN_SHUTTER, 1.0f, 1.0f);
            particles(player, ParticleTypes.HAPPY_VILLAGER, 16, 0.1);
        } else {
            sound(player, SoundEvents.ITEM_FRAME_ADD_ITEM, 0.8f, 1.2f);
        }
    }

    /** Smithing, Disenchant: an enchantment lifted off a piece and onto a book. */
    public static void disenchanted(ServerPlayer player) {
        sound(player, SoundEvents.CHISELED_BOOKSHELF_PICKUP_ENCHANTED, 1.0f, 1.0f);
        particles(player, ParticleTypes.ENCHANTED_HIT, 12, 0.1);
    }

    /**
     * Smithing, Reforge: three outcomes, three sounds.
     *
     * <p>The gamble is the whole perk, so it has to be heard before it is read. A rise is the
     * anvil's working sound pitched up and bright, a fall is the anvil landing, dropped low, and a
     * hold is the plain working sound: nothing happened, and it sounds like nothing happened.
     */
    public static void reforged(ServerPlayer player, int change) {
        if (change > 0) {
            sound(player, SoundEvents.ANVIL_USE, 1.0f, 1.4f);
            particles(player, ParticleTypes.HAPPY_VILLAGER, 16, 0.1);
        } else if (change < 0) {
            sound(player, SoundEvents.ANVIL_LAND, 0.9f, 0.6f);
            particles(player, ParticleTypes.SMOKE, 16, 0.05);
        } else {
            sound(player, SoundEvents.ANVIL_USE, 0.7f, 1.0f);
        }
    }

    /**
     * Mining, Tailings: a block that went nowhere.
     *
     * <p>A sponge soaking something up, which is as close as the game has to a sound for a thing
     * being swallowed. Kept quiet and rationed by the perk itself, because on a long dig most of
     * what breaks is spoil and a cue on every block would be punishment rather than feedback.
     */
    public static void voided(ServerPlayer player) {
        sound(player, SoundEvents.SPONGE_ABSORB, 0.35f, 1.6f);
    }

    /** Mining, Tailings: the list switched on or off, which deserves to be unmistakable. */
    public static void tailingsSwitched(ServerPlayer player, boolean on) {
        if (on) {
            sound(player, SoundEvents.COMPOSTER_FILL_SUCCESS, 1.0f, 0.8f);
            particles(player, ParticleTypes.SMOKE, 12, 0.05);
        } else {
            sound(player, SoundEvents.COMPOSTER_EMPTY, 1.0f, 1.2f);
        }
    }

    /** Mining, Tailings: the list itself changed. */
    public static void tailingsEdited(ServerPlayer player) {
        sound(player, SoundEvents.BUNDLE_INSERT, 1.0f, 1.0f);
    }

    /**
     * Mining, Blast Mining: a charge lit from a distance.
     *
     * <p>Two sounds reach the player, and that is deliberate. The fuse itself plays where the TNT
     * is, so a charge a hundred blocks off may be too faint to hear; this is the striker in the
     * player's own hand, which confirms that the click did something even when the blast does not.
     */
    public static void blastLit(ServerPlayer player) {
        sound(player, SoundEvents.FLINTANDSTEEL_USE, 1.0f, 0.8f);
        particles(player, ParticleTypes.FLAME, 8, 0.02);
    }

    /** Mining, Blast Mining: your own charge, taken on the chin. */
    public static void blastShrugged(ServerPlayer player) {
        sound(player, SoundEvents.SHIELD_BLOCK.value(), 1.0f, 0.7f);
        particles(player, ParticleTypes.SMOKE, 16, 0.05);
    }

    /**
     * Fishing, Shake: something torn loose off a hooked mob.
     *
     * <p>A lead snapping, which is the closest the game has to the sound of a thing being pulled
     * off something else. It plays twice for the same reason the blast cue does: once at the mob,
     * where the item is now falling, and once quieter at the angler, who may be twenty blocks away
     * and would otherwise hear nothing at all.
     */
    public static void shaken(ServerPlayer angler, Entity mob) {
        sound(mob, SoundEvents.LEAD_BREAK, 1.0f, 0.9f);
        particles(mob, ParticleTypes.SWEEP_ATTACK, 1, 0.0);
        sound(angler, SoundEvents.LEAD_BREAK, 0.5f, 1.2f);
    }

    /** Fishing, Magic Hunter: a book came up instead of a trinket. */
    public static void magicFound(ServerPlayer angler) {
        sound(angler, SoundEvents.ENCHANTMENT_TABLE_USE, 1.0f, 1.0f);
        particles(angler, ParticleTypes.ENCHANT, 20, 0.2);
    }

    /** An active ability is armed and waiting to be spent: a beacon powering up. */
    public static void abilityArmed(ServerPlayer player) {
        sound(player, SoundEvents.BEACON_ACTIVATE, 0.6f, 1.4f);
    }

    /** An active ability has fired. */
    public static void abilityFired(ServerPlayer player) {
        sound(player, SoundEvents.CONDUIT_ACTIVATE, 0.8f, 1.0f);
    }

    /** An active ability has finished cooling down. */
    public static void abilityReady(ServerPlayer player) {
        sound(player, SoundEvents.BEACON_AMBIENT, 0.5f, 1.6f);
    }

    // ---- How a sound or a particle actually reaches the player ----

    /**
     * Plays a sound where this entity is, heard by everyone nearby including the player.
     *
     * <p>Passing no excluded entity matters. A player is normally left out of their own sounds,
     * because the client plays those locally from the player's own actions; a sound the server
     * decides on has nobody to play it client-side, so leaving the player out would mean the one
     * person who needs to hear it is the one person who does not.
     */
    public static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        if (at.level() instanceof ServerLevel level) {
            level.playSound(null, at.getX(), at.getY(), at.getZ(),
                    sound, SoundSource.PLAYERS, volume, pitch);
        }
    }

    /** Puts particles around the middle of an entity, where a hit reads as having landed. */
    public static void particles(Entity at, ParticleOptions particle, int count, double speed) {
        if (at.level() instanceof ServerLevel level) {
            level.sendParticles(particle,
                    at.getX(), at.getY() + at.getBbHeight() * 0.5, at.getZ(),
                    count, 0.3, 0.3, 0.3, speed);
        }
    }
}
