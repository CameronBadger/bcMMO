package dev.badger.mcmmo.feedback;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * The sounds and particles a perk uses to say that it did something.
 *
 * <p>Every sound here is one the game already ships, used for the thing it already means: the
 * critical-hit sound for a hit that landed harder, the missed-swing sound for a blow that was
 * turned aside, the experience sound for a level. Inventing new ones would mean teaching players a
 * new vocabulary for mechanics they already understand.
 *
 * <p>Only the perks that fire <em>sometimes</em> make a noise. A perk that fires on every single
 * hit, such as Crush or Momentum below full streak, is deliberately silent: a sound on every swing
 * stops being information within a minute and becomes something to turn off.
 */
public final class Feedback {
    private Feedback() {
    }

    /**
     * Plays a sound where this entity is, heard by everyone nearby including the player.
     *
     * <p>Passing no excluded entity matters. A player is normally left out of their own sounds,
     * because the client plays them locally from the player's own actions; a sound the server
     * decides on has nobody to play it client-side, so leaving the player out would mean the one
     * person who needs to hear it is the one person who does not.
     */
    public static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        if (at.level() instanceof ServerLevel level) {
            level.playSound(null, at.getX(), at.getY(), at.getZ(),
                    sound, SoundSource.PLAYERS, volume, pitch);
        }
    }

    /** As above, for a player, which is the common case. */
    public static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        sound((Entity) player, sound, volume, pitch);
    }

    /** Puts particles around the middle of an entity, where a hit would read as having landed. */
    public static void particles(Entity at, ParticleOptions particle, int count, double speed) {
        if (at.level() instanceof ServerLevel level) {
            level.sendParticles(particle,
                    at.getX(), at.getY() + at.getBbHeight() * 0.5, at.getZ(),
                    count, 0.3, 0.3, 0.3, speed);
        }
    }
}
