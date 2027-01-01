package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Ability;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * The two abilities that are a burst of digging speed: Super Breaker and Giga Drill Breaker.
 *
 * <p>They are the same mechanic on two different tools, so they are one class told which skill
 * it is working for. The strength does not scale with level and is not meant to: each skill file
 * names the exact Haste level that makes the tool break its hardest block in a single tick, with
 * the arithmetic written out beside it. Nothing in vanilla reaches past Haste II, so the window
 * genuinely changes what digging is rather than making it a little quicker. What scales with
 * level is how long the window lasts, which is how mcMMO does it too.
 *
 * <p>mcMMO's triple drops are deliberately absent from both. This server does not need the ore.
 */
public final class HasteBurst {
    private static final int TICKS_PER_SECOND = 20;

    private final SkillRegistry registry;
    private final AbilityEngine engine;
    private final String skillId;

    public HasteBurst(SkillRegistry registry, AbilityEngine engine, String skillId) {
        this.registry = registry;
        this.engine = engine;
        this.skillId = skillId;
    }

    /** Breaking a block while armed spends the ability and opens the window. */
    public void onBlockBroken(ServerPlayer player) {
        SkillDefinition skill = registry.get(skillId).orElse(null);
        Ability ability = skill == null ? null : skill.activeAbility().orElse(null);
        if (ability == null || ability.effectLevel() <= 0) {
            return;
        }

        int seconds = engine.spend(player, skillId);
        if (seconds <= 0) {
            return;
        }

        // The amplifier is one below the level a player would call it: amplifier 0 is Haste I.
        player.addEffect(new MobEffectInstance(MobEffects.HASTE,
                seconds * TICKS_PER_SECOND, ability.effectLevel() - 1, true, false));
        Feedback.hasteGranted(player);
    }
}
