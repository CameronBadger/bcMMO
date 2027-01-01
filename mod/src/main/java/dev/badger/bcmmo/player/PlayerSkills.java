package dev.badger.bcmmo.player;

import dev.badger.bcmmo.data.Ability;
import dev.badger.bcmmo.data.Milestone;
import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.hud.ProgressHud;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Reads and writes a player's skills, and tells them when something changes.
 *
 * <p>State rides on Fabric's attachment API, so it saves with the player file and survives death
 * without a mixin anywhere.
 */
public final class PlayerSkills {
    public static final Identifier ATTACHMENT_ID =
            // Still mcmmo_fabric after the rename to bcMMO: this string is in every save
            // file, and changing it would hide saved data rather than rename it.
            Identifier.fromNamespaceAndPath("mcmmo_fabric", "skills");

    private static AttachmentType<SkillState> attachment;

    private PlayerSkills() {
    }

    public static void register() {
        attachment = AttachmentRegistry.create(ATTACHMENT_ID, builder -> builder
                .persistent(SkillState.CODEC)
                .copyOnDeath()
                .initializer(SkillState::empty));
    }

    private static AttachmentType<SkillState> attachment() {
        if (attachment == null) {
            throw new IllegalStateException("PlayerSkills.register() has not run yet");
        }
        return attachment;
    }

    public static SkillState of(ServerPlayer player) {
        return player.getAttachedOrCreate(attachment());
    }

    private static void store(ServerPlayer player, SkillState state) {
        player.setAttached(attachment(), state);
    }

    public static int level(ServerPlayer player, SkillDefinition skill) {
        return skill.xp.levelFor(of(player).total(skill.id));
    }

    public static double total(ServerPlayer player, SkillDefinition skill) {
        return of(player).total(skill.id);
    }

    /**
     * Awards experience, saves it, and announces any level crossed.
     *
     * @return the level after the award
     */
    public static int award(ServerPlayer player, SkillDefinition skill, double amount) {
        if (amount <= 0.0) {
            return level(player, skill);
        }

        SkillState state = of(player);
        int before = skill.xp.levelFor(state.total(skill.id));
        double after = state.add(skill.id, amount);
        store(player, state);
        ProgressHud.activity(player, skill);

        int now = skill.xp.levelFor(after);
        if (now > before) {
            announce(player, skill, before, now);
        }
        return now;
    }

    public static void setLevel(ServerPlayer player, SkillDefinition skill, int level) {
        SkillState state = of(player);
        state.set(skill.id, skill.xp.totalXpForLevel(level));
        store(player, state);
    }

    /**
     * Says that a level was reached, and names anything it unlocked.
     *
     * <p>Two sounds, both the game's own. A level is a short bright ping, because levels arrive
     * often and anything louder would wear out. An unlock is the experience-level fanfare, which
     * already means "something new is available" to anyone who has played the game, and it
     * replaces the ping rather than piling on top of it.
     */
    private static void announce(ServerPlayer player, SkillDefinition skill, int before, int now) {
        int gained = now - before;
        String headline = gained == 1
                ? skill.displayName + " is now level " + now
                : skill.displayName + " is now level " + now + " (up " + gained + ")";
        player.sendSystemMessage(Component.literal(headline));

        boolean unlockedSomething = false;

        for (Milestone milestone : skill.milestones) {
            if (milestone.level() > before && milestone.level() <= now) {
                player.sendSystemMessage(Component.literal(
                        "Unlocked: " + milestone.name() + " \u2014 " + milestone.effect()));
                unlockedSomething = true;
            }
        }

        // A perk that was waiting for a level is an unlock too, and was never announced before.
        for (Perk perk : skill.perks) {
            if (perk.unlockedAt != null && perk.unlockedAt > before && perk.unlockedAt <= now) {
                // The perk's own notes are design prose and far too long for chat, so this
                // names it and leaves the detail to /skills <skill>.
                player.sendSystemMessage(Component.literal(
                        "Unlocked: " + perk.name + " \u2014 see /skills " + skill.id));
                unlockedSomething = true;
            }
        }

        Ability ability = skill.activeAbility().orElse(null);
        if (ability != null && ability.unlockedAt() > before && ability.unlockedAt() <= now) {
            player.sendSystemMessage(Component.literal("Unlocked: " + ability.name()
                    + " \u2014 " + ability.trigger()));
            unlockedSomething = true;
        }

        if (unlockedSomething) {
            Feedback.unlocked(player);
        } else {
            Feedback.levelReached(player);
        }
    }

    /** The skill a name refers to, accepting either the id or the display name. */
    public static Optional<SkillDefinition> resolve(SkillRegistry registry, String name) {
        String wanted = name.toLowerCase(java.util.Locale.ROOT);
        return registry.all().stream()
                .filter(s -> s.id.equals(wanted)
                        || s.displayName.toLowerCase(java.util.Locale.ROOT).equals(wanted))
                .findFirst();
    }
}
