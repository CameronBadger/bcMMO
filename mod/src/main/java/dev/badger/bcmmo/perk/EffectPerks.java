package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The perks that work by handing the player one of the game's own effects.
 *
 * <p>Both are granted briefly and refreshed while the activity continues, which is what makes them
 * read as part of doing the thing rather than as a buff the player switched on.
 *
 * <p>An effect's strength comes in whole steps, so a perk written as a smooth percentage lands on
 * the nearest step the game offers. The design document records that as a known coarseness rather
 * than pretending the curve is followed exactly.
 */
public final class EffectPerks {
    /** How long the granted effects last. Short, because they are refreshed by carrying on. */
    private static final int EFFECT_TICKS = 4 * 20;

    /** One step of vanilla Speed, as a percentage. Speed I is twenty percent. */
    private static final double SPEED_STEP_PERCENT = 20.0;

    private final SkillRegistry registry;

    public EffectPerks(SkillRegistry registry) {
        this.registry = registry;
    }

    /**
     * Woodcutting Rhythm: breaking a log grants haste, refreshed by the next log.
     *
     * <p>The point of the perk is the top rank. A log is hardness two, so instant breaking needs a
     * mining speed of sixty; an Efficiency V netherite axe reaches thirty-five and Haste III takes
     * it to fifty-six. Only Haste IV gets there, and Haste IV cannot be had in vanilla at all.
     */
    public void onLogBroken(ServerPlayer player, BlockState state) {
        if (!Perks.earns(player)) {
            return;
        }

        SkillDefinition woodcutting = registry.get("woodcutting").orElse(null);
        if (woodcutting == null) {
            return;
        }

        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (!woodcutting.xp.sources.containsKey(blockId)) {
            return;
        }

        int rank = (int) Math.round(Perks.value(player, woodcutting, "rhythm"));
        if (rank <= 0) {
            return;
        }
        if (isNew(player, MobEffects.HASTE, rank - 1)) {
            Feedback.hasteGranted(player);
        }
        player.addEffect(new MobEffectInstance(MobEffects.HASTE, EFFECT_TICKS, rank - 1, true, false));
    }

    /**
     * Whether granting this effect would be news to the player.
     *
     * <p>Both of these are refreshed constantly, every log or every tick on the path, so a sound
     * each time would be a drone. This asks whether the player is about to gain something they do
     * not already have: no effect at all, or a weaker one than this. Stepping onto a path with a
     * beacon's haste already running is therefore silent, which is right, because nothing changed.
     */
    private static boolean isNew(ServerPlayer player, Holder<MobEffect> effect, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        return current == null || current.getAmplifier() < amplifier;
    }

    /**
     * Acrobatics Trailblazer: walking on a dirt path is faster.
     *
     * <p>Checked every tick, and the effect outlives the step by a few seconds, so crossing a
     * junction or a gap in the path does not stutter. This is the one mechanic that gives a path
     * block a reason to exist; vanilla gives it none.
     *
     * <p>The top rank is Speed IV. A potion of swiftness gives Speed II and a beacon gives Speed
     * I, so anything at or below Speed II is something the player already had; only the ranks
     * above it make the perk worth the levels.
     */
    public void tick(MinecraftServer server) {
        SkillDefinition acrobatics = registry.get("acrobatics").orElse(null);
        if (acrobatics == null) {
            return;
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!Perks.earns(player) || !player.onGround()) {
                continue;
            }

            double percent = Perks.value(player, acrobatics, "trailblazer");
            if (percent < SPEED_STEP_PERCENT / 2.0) {
                continue;
            }

            BlockPos underfoot = player.blockPosition().below();
            String blockId = BuiltInRegistries.BLOCK
                    .getKey(player.level().getBlockState(underfoot).getBlock()).toString();
            if (!blockId.equals("minecraft:dirt_path")) {
                continue;
            }

            int step = (int) Math.round(percent / SPEED_STEP_PERCENT);
            if (step <= 0) {
                continue;
            }
            if (isNew(player, MobEffects.SPEED, step - 1)) {
                Feedback.speedGranted(player);
            }
            player.addEffect(new MobEffectInstance(
                    MobEffects.SPEED, EFFECT_TICKS, step - 1, true, false));
        }
    }
}
