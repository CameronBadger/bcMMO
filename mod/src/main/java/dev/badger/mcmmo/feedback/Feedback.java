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
 * <p>Every sound here is one the game already ships, used for what it already means: the
 * critical-hit sound for a blow that landed harder, the missed-swing sound for one turned aside,
 * the item-pickup sound for something returned to the pack, a beacon powering up for an ability
 * armed. Inventing new ones would mean teaching players a second vocabulary for mechanics they
 * already understand.
 *
 * <p>The perks that fire on every single blow are quiet rather than absent. Momentum and Crush
 * are a third of the volume of the perks that fire sometimes, so they sit under the game's own
 * hit sound instead of over it: present when listened for, not a sound effect on every swing.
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

    /** Axes, Critical Strikes: the hit landed twice over. */
    public static void criticalHit(Entity victim) {
        sound(victim, SoundEvents.PLAYER_ATTACK_CRIT, 1.0f, 1.0f);
        particles(victim, ParticleTypes.CRIT, 12, 0.3);
    }

    /** Swords, Finisher: the same sound dropped low, which reads as heavier and final. */
    public static void finished(Entity victim) {
        sound(victim, SoundEvents.PLAYER_ATTACK_CRIT, 1.0f, 0.6f);
        particles(victim, ParticleTypes.ENCHANTED_HIT, 16, 0.4);
    }

    /**
     * Swords, Momentum: quiet on every hit, with the pitch climbing as the streak builds.
     *
     * <p>Momentum adds to every blow, so this is deliberately a third of the volume of the perks
     * that fire sometimes. The rising pitch is the information: a player can hear the streak
     * building without a word on screen, and hear it reset when they are hit.
     */
    public static void momentumBuilding(ServerPlayer player, int streak, int fullStreak) {
        float pitch = 0.9f + 0.1f * Math.min(streak, fullStreak);
        sound(player, SoundEvents.PLAYER_ATTACK_WEAK, 0.35f, pitch);
    }

    /** Swords, Momentum at full strength: once, louder, with sparks. */
    public static void momentumFull(ServerPlayer player) {
        sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.8f, 1.4f);
        particles(player, ParticleTypes.CRIT, 6, 0.1);
    }

    /** Axes, Disarm: the sound of something being taken out of a frame, and a sweep. */
    public static void disarmed(Entity victim) {
        sound(victim, SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.0f, 0.8f);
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

    /** Swords, Lifesteal: a small glug and a heart or two. */
    public static void healed(ServerPlayer player) {
        sound(player, SoundEvents.BOTTLE_FILL, 0.4f, 1.6f);
        particles(player, ParticleTypes.HEART, 3, 0.05);
    }

    /** Archery, Arrow Retrieval: the item-pickup sound, pitched up. */
    public static void arrowBack(ServerPlayer player) {
        sound(player, SoundEvents.ITEM_PICKUP, 0.6f, 1.4f);
    }

    /** Herbalism, Double Drops: a bright chime at the block, and the bone-meal sparkle. */
    public static void extraDrop(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.5f, 1.4f);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.0);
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
