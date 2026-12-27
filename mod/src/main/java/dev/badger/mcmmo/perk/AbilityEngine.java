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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Arming, the window and the cooldown, for every active ability there is.
 *
 * <p>All six abilities behave the same way around the edges: a right-click at nothing with the
 * right tool arms them, the next qualifying action spends the arm and opens a window, and the
 * cooldown runs from the moment the window opens. Only what happens *during* the window differs,
 * and that lives in a class of its own per ability. This holds everything else once.
 *
 * <p><b>Why a click at nothing.</b> The game reports a right-click on a block to a mod in the
 * same breath as a right-click at thin air, because most tools do nothing to most blocks. So the
 * mod traces the player's line of sight itself and only arms when it finds no block. Without
 * that, every attempt to right-click a wall would arm an ability by accident.
 *
 * <p><b>Why an axe arms two.</b> Tree Feller and Skull Splitter are both armed by an axe, which
 * is how mcMMO does it as well. Rather than ask the player which they meant, both are armed and
 * whichever is spent first takes it: breaking a log spends Tree Feller, striking a mob spends
 * Skull Splitter, and the other simply lapses when its arming window runs out. Nothing is
 * consumed by arming, so a lapsed arm costs the player nothing.
 *
 * <p>All of it is held in memory. A restart forgets it, which costs a player at most one
 * cooldown and never takes anything away.
 */
public final class AbilityEngine {
    private static final int TICKS_PER_SECOND = 20;

    private final SkillRegistry registry;
    private final Map<UUID, Map<String, State>> states = new HashMap<>();
    private long ticks;

    public AbilityEngine(SkillRegistry registry) {
        this.registry = registry;
    }

    /** One player's state for one ability. Touched only from the server thread. */
    private static final class State {
        long armedUntil;
        long activeUntil;
        long readyAt;
        boolean toldThemItIsReady = true;
    }

    public void forget(UUID playerId) {
        states.remove(playerId);
    }

    /** The skill and its ability, when that skill has one at all. */
    private Optional<Ability> abilityOf(String skillId) {
        return registry.get(skillId).flatMap(SkillDefinition::activeAbility);
    }

    private State stateOf(ServerPlayer player, String skillId) {
        return states.computeIfAbsent(player.getUUID(), id -> new HashMap<>())
                .computeIfAbsent(skillId, id -> new State());
    }

    /**
     * True while this player's window for that ability is open.
     *
     * <p>This is the question every ability's own class asks on every block broken or blow
     * landed, so it does no work beyond a map lookup and a comparison.
     */
    public boolean isActive(ServerPlayer player, String skillId) {
        Map<String, State> mine = states.get(player.getUUID());
        if (mine == null) {
            return false;
        }
        State state = mine.get(skillId);
        return state != null && ticks < state.activeUntil;
    }

    /**
     * A right-click with some tool: arm every ability that tool arms.
     *
     * <p>Says nothing and changes nothing when the click was at a block, when the tool is wrong,
     * when the level is too low, or when a window is already open.
     */
    public void onUseItem(Player rawPlayer, InteractionHand hand) {
        if (!(rawPlayer instanceof ServerPlayer player) || hand != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!Perks.earns(player)) {
            return;
        }

        String item = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).getPath();
        List<String> armable = new ArrayList<>();
        for (SkillDefinition skill : registry.all()) {
            Ability ability = skill.activeAbility().orElse(null);
            if (ability == null || ability.tool().isEmpty() || !matches(item, ability.tool())) {
                continue;
            }
            if (!Perks.isBuiltAbility(skill.id, ability.id())) {
                continue;
            }
            if (PlayerSkills.level(player, skill) < ability.unlockedAt()) {
                continue;
            }
            armable.add(skill.id);
        }
        if (armable.isEmpty()) {
            return;
        }

        // Only a click at nothing arms it, so right-clicking a block stays harmless. Traced once
        // for the whole set rather than per ability.
        HitResult looking = player.pick(player.blockInteractionRange(), 1.0f, false);
        if (looking.getType() != HitResult.Type.MISS) {
            return;
        }

        List<String> armed = new ArrayList<>();
        for (String skillId : armable) {
            Ability ability = abilityOf(skillId).orElseThrow();
            State state = stateOf(player, skillId);
            if (ticks < state.activeUntil || ticks < state.armedUntil) {
                continue;
            }
            if (ticks < state.readyAt) {
                long left = (state.readyAt - ticks + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
                player.sendSystemMessage(Component
                        .literal(ability.name() + " is cooling down: " + left + "s")
                        .withStyle(ChatFormatting.GRAY));
                continue;
            }
            state.armedUntil = ticks + (long) ability.armSeconds() * TICKS_PER_SECOND;
            armed.add(ability.name());
        }

        if (armed.isEmpty()) {
            return;
        }
        Feedback.abilityArmed(player);
        player.sendSystemMessage(Component
                .literal(String.join(" and ", armed) + " ready \u2014 "
                        + (armed.size() > 1 ? "break a log or strike" : "go"))
                .withStyle(ChatFormatting.GREEN));
    }

    /**
     * Spend an arm and open the window.
     *
     * @return the number of seconds the window will last, or zero when there was nothing armed.
     *         Callers use the zero to mean "carry on as normal", so this is the one call that
     *         decides whether an ability fired at all.
     */
    public int spend(ServerPlayer player, String skillId) {
        Map<String, State> mine = states.get(player.getUUID());
        if (mine == null) {
            return 0;
        }
        State state = mine.get(skillId);
        if (state == null || ticks >= state.armedUntil || !Perks.earns(player)) {
            return 0;
        }

        SkillDefinition skill = registry.get(skillId).orElse(null);
        Ability ability = skill == null ? null : skill.activeAbility().orElse(null);
        if (ability == null) {
            return 0;
        }

        int seconds = ability.durationSeconds(PlayerSkills.level(player, skill));
        if (seconds <= 0) {
            return 0;
        }

        state.armedUntil = 0;
        state.activeUntil = ticks + (long) seconds * TICKS_PER_SECOND;
        state.readyAt = ticks + (long) ability.cooldownSeconds() * TICKS_PER_SECOND;
        state.toldThemItIsReady = false;

        Feedback.abilityFired(player);
        player.sendSystemMessage(Component
                .literal(ability.name() + "! " + seconds + "s")
                .withStyle(ChatFormatting.GOLD));
        return seconds;
    }

    /** Counts the ticks, and says so once per ability when its cooldown has run out. */
    public void tick(MinecraftServer server) {
        ticks++;
        if (states.isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Map<String, State> mine = states.get(player.getUUID());
            if (mine == null) {
                continue;
            }
            for (Map.Entry<String, State> entry : mine.entrySet()) {
                State state = entry.getValue();
                if (state.toldThemItIsReady || ticks < state.readyAt) {
                    continue;
                }
                state.toldThemItIsReady = true;
                Feedback.abilityReady(player);
                abilityOf(entry.getKey()).ifPresent(ability -> player.sendSystemMessage(Component
                        .literal(ability.name() + " is ready again")
                        .withStyle(ChatFormatting.DARK_GREEN)));
            }
        }
    }

    /**
     * Whether a held item is the tool an ability names.
     *
     * <p>The data writes a suffix, such as {@code _pickaxe}, because recent versions describe a
     * weapon with data components rather than a class per weapon, so there is no PickaxeItem to
     * test against. A name with no underscore, such as {@code mace}, is matched whole.
     */
    private static boolean matches(String itemPath, String tool) {
        return tool.startsWith("_") ? itemPath.endsWith(tool) : itemPath.equals(tool);
    }
}
