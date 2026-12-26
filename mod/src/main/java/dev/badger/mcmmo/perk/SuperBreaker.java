package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Ability;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mining's Super Breaker: a burst of mining speed, armed by the player and then spent.
 *
 * <p>The strength is the whole point of the perk and does not scale: it is set in the skill file
 * at the exact level that breaks deepslate in a single tick with an Efficiency V pickaxe, which
 * is Haste IX. Nothing in vanilla reaches past Haste II, so the window genuinely changes what
 * mining is rather than making it a little quicker. What scales with level is how long the
 * window lasts, which is how mcMMO does it too.
 *
 * <p>Arming needs a right-click with a pickaxe at nothing in particular. The game reports a
 * right-click on a block to a mod in the same breath as a right-click at thin air, because a
 * pickaxe does nothing to a block, so the mod traces the player's line of sight itself and only
 * arms when it finds no block. Without that, every attempt to right-click a wall would arm the
 * ability by accident.
 *
 * <p>Arming, the window and the cooldown are all held in memory. A restart forgets them, which
 * costs a player at most one cooldown and never takes anything away.
 */
public final class SuperBreaker {
    private static final int TICKS_PER_SECOND = 20;

    private final SkillRegistry registry;
    private final Map<UUID, State> states = new HashMap<>();
    private long ticks;

    public SuperBreaker(SkillRegistry registry) {
        this.registry = registry;
    }

    /** Everything one player's ability is doing. Touched only from the server thread. */
    private static final class State {
        long armedUntil;
        long activeUntil;
        long readyAt;
        boolean toldThemItIsReady = true;
    }

    public void forget(UUID playerId) {
        states.remove(playerId);
    }

    /**
     * Right-click with a pickaxe: arm the ability, or say why it cannot be armed.
     *
     * <p>Returns nothing, in the sense the game understands as "no opinion", so the click goes on
     * to do whatever it would have done anyway.
     */
    public void onUseItem(Player rawPlayer, InteractionHand hand) {
        if (!(rawPlayer instanceof ServerPlayer player) || hand != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!Perks.earns(player) || !holdingPickaxe(player)) {
            return;
        }

        SkillDefinition mining = registry.get("mining").orElse(null);
        if (mining == null) {
            return;
        }
        Ability ability = mining.activeAbility().orElse(null);
        if (ability == null) {
            return;
        }

        int level = PlayerSkills.level(player, mining);
        if (level < ability.unlockedAt()) {
            return;
        }

        // Only a click at nothing arms it, so right-clicking a block stays harmless.
        HitResult looking = player.pick(player.blockInteractionRange(), 1.0f, false);
        if (looking.getType() != HitResult.Type.MISS) {
            return;
        }

        State state = states.computeIfAbsent(player.getUUID(), id -> new State());
        if (ticks < state.activeUntil) {
            return;
        }
        if (ticks < state.readyAt) {
            long left = (state.readyAt - ticks + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
            player.sendSystemMessage(Component
                    .literal(ability.name() + " is cooling down: " + left + "s")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        if (ticks < state.armedUntil) {
            return;
        }

        state.armedUntil = ticks + (long) ability.armSeconds() * TICKS_PER_SECOND;
        Feedback.abilityArmed(player);
        player.sendSystemMessage(Component
                .literal(ability.name() + " ready \u2014 break a block")
                .withStyle(ChatFormatting.GREEN));
    }

    /** Breaking a block while armed spends the ability and starts the window. */
    public void onBlockBroken(ServerPlayer player) {
        State state = states.get(player.getUUID());
        if (state == null || ticks >= state.armedUntil || !Perks.earns(player)) {
            return;
        }
        if (!holdingPickaxe(player)) {
            return;
        }

        SkillDefinition mining = registry.get("mining").orElse(null);
        if (mining == null) {
            return;
        }
        Ability ability = mining.activeAbility().orElse(null);
        if (ability == null || ability.effectLevel() <= 0) {
            return;
        }

        int level = PlayerSkills.level(player, mining);
        int seconds = ability.durationSeconds(level);
        if (seconds <= 0) {
            return;
        }

        state.armedUntil = 0;
        state.activeUntil = ticks + (long) seconds * TICKS_PER_SECOND;
        state.readyAt = ticks + (long) ability.cooldownSeconds() * TICKS_PER_SECOND;
        state.toldThemItIsReady = false;

        player.addEffect(new MobEffectInstance(MobEffects.HASTE,
                seconds * TICKS_PER_SECOND, ability.effectLevel() - 1, true, false));
        Feedback.abilityFired(player);
        player.sendSystemMessage(Component
                .literal(ability.name() + "! " + seconds + "s")
                .withStyle(ChatFormatting.GOLD));
    }

    /** Counts the ticks, and says so once when the cooldown has run out. */
    public void tick(MinecraftServer server) {
        ticks++;
        if (states.isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            State state = states.get(player.getUUID());
            if (state == null || state.toldThemItIsReady || ticks < state.readyAt) {
                continue;
            }
            state.toldThemItIsReady = true;
            Feedback.abilityReady(player);
            registry.get("mining")
                    .flatMap(SkillDefinition::activeAbility)
                    .ifPresent(ability -> player.sendSystemMessage(Component
                            .literal(ability.name() + " is ready again")
                            .withStyle(ChatFormatting.DARK_GREEN)));
        }
    }

    private static boolean holdingPickaxe(ServerPlayer player) {
        return BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem())
                .getPath().endsWith("_pickaxe");
    }
}
