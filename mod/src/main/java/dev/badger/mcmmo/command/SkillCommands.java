package dev.badger.mcmmo.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.badger.mcmmo.data.Milestone;
import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.hud.ProgressHud;
import dev.badger.mcmmo.perk.PerkLog;
import dev.badger.mcmmo.perk.Perks;
import dev.badger.mcmmo.perk.Tailings;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionProviderCheck;

import java.util.Locale;
import java.util.Optional;

/**
 * The player-facing commands.
 *
 * <pre>
 *   /skills                          every skill, with its level
 *   /skills &lt;skill&gt;                  one skill in full: perks, their current values, what is next
 *   /skills set &lt;player&gt; &lt;skill&gt; &lt;level&gt;   operators only
 *   /skills add &lt;player&gt; &lt;skill&gt; &lt;xp&gt;      operators only
 *   /skills display [on|off]         the progress line above your own hotbar
 *   /skills hits [on|off]            a readout of what every hit paid, for checking perks
 *   /skills tailings                 your spoil list: block types that yield nothing when mined
 *   /skills tailings on|off          start or stop voiding them; the list itself is kept
 *   /skills tailings add &lt;block&gt;     name a type as spoil, which has to be typed twice
 *   /skills tailings remove &lt;block&gt;  take one off the list
 *   /skills tailings clear           empty the list
 * </pre>
 */
public final class SkillCommands {
    /**
     * Who may run the administrative subcommands.
     *
     * <p>This cannot be a lambda. Minecraft 26.x has to be able to describe a command's
     * permission rule to the client, and to serialise it, so {@code requires} only accepts a
     * check it recognises; an arbitrary predicate is rejected at registration time with
     * {@code UnsupportedOperationException: Unsupported predicate}, which happens while the
     * command tree is built and therefore takes the whole world down with it.
     *
     * <p>{@code LEVEL_GAMEMASTERS} is operator level 2, the same level vanilla asks for on
     * {@code /give} and {@code /tp}.
     */
    private static final PermissionProviderCheck<CommandSourceStack> OPERATOR =
            new PermissionProviderCheck<>(CommandPermissionLevels.LEVEL_GAMEMASTERS);

    private SkillCommands() {
    }

    /**
     * Sends a line to the player the command is about, rather than to whoever ran it.
     *
     * <p>Those are the same person when a player types the command. They are not when a command
     * block or an {@code /execute as} runs it: Minecraft changes which entity a command acts on
     * without changing where its reply goes, so the reply lands in the command block's own output
     * box, which nobody reads. Writing to the player directly makes a button on a wall behave the
     * same as typing.
     *
     * <p>The operator subcommands deliberately do not use this. {@code /skills set} and
     * {@code /skills add} report to whoever ran them, which is where an administrative
     * confirmation belongs, and they still broadcast to other operators.
     */
    private static void tell(ServerPlayer player, String line) {
        player.sendSystemMessage(Component.literal(line));
    }

    /** The same, for a line that reports the player got something wrong. */
    private static void tellFailure(ServerPlayer player, String line) {
        player.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.RED));
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                                SkillRegistry registry, Tailings tailings) {
        dispatcher.register(Commands.literal("skills")
                .executes(context -> listAll(context, registry))
                .then(Commands.literal("set")
                        .requires(OPERATOR)
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("skill", StringArgument.word())
                                        .suggests(skillNames(registry))
                                        .then(Commands.argument("level",
                                                        IntegerArgument.integer(0))
                                                .executes(context ->
                                                        setLevel(context, registry))))))
                .then(Commands.literal("add")
                        .requires(OPERATOR)
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("skill", StringArgument.word())
                                        .suggests(skillNames(registry))
                                        .then(Commands.argument("xp",
                                                        DoubleArgument.doubleArg(0))
                                                .executes(context ->
                                                        addXp(context, registry))))))
                .then(Commands.literal("display")
                        .executes(SkillCommands::showDisplay)
                        .then(Commands.literal("on")
                                .executes(context -> setDisplay(context, true)))
                        .then(Commands.literal("off")
                                .executes(context -> setDisplay(context, false))))
                .then(Commands.literal("hits")
                        .executes(SkillCommands::showHits)
                        .then(Commands.literal("on")
                                .executes(context -> setHits(context, true)))
                        .then(Commands.literal("off")
                                .executes(context -> setHits(context, false))))
                .then(Commands.literal("tailings")
                        .executes(context -> tailingsList(context, tailings))
                        .then(Commands.literal("on")
                                .executes(context -> tailingsSwitch(context, tailings, true)))
                        .then(Commands.literal("off")
                                .executes(context -> tailingsSwitch(context, tailings, false)))
                        .then(Commands.literal("clear")
                                .executes(context -> tailingsClear(context, tailings)))
                        .then(Commands.literal("add")
                                .then(Commands.argument("block",
                                                StringArgument.greedyString())
                                        .suggests(blockNames())
                                        .executes(context ->
                                                tailingsAdd(context, tailings))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("block",
                                                StringArgument.greedyString())
                                        .suggests(blockNames())
                                        .executes(context ->
                                                tailingsRemove(context, tailings)))))
                .then(Commands.argument("skill", StringArgument.word())
                        .suggests(skillNames(registry))
                        .executes(context -> describe(context, registry))));
    }

    /**
     * Suggests skill names as the player types.
     *
     * <p>This cannot be a bare Brigadier lambda either. Minecraft 26.x has to tell the client
     * how a node's suggestions are produced, so it only accepts a suggestion it recognises;
     * anything else is rejected at registration time. Wrapping it as server-only means the
     * client is told to ask the server, which is right here: the answer depends on which
     * skills this server loaded.
     */
    private static SuggestionProvider<CommandSourceStack> skillNames(SkillRegistry registry) {
        return SuggestionProviders.serverOnly((server, context, builder) -> {
            String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (String id : registry.ids()) {
                if (id.startsWith(typed)) {
                    builder.suggest(id);
                }
            }
            return builder.buildFuture();
        });
    }

    private static int listAll(CommandContext<CommandSourceStack> context, SkillRegistry registry)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        tell(player, "Your skills");

        for (SkillDefinition skill : registry.all()) {
            int level = PlayerSkills.level(player, skill);
            double total = PlayerSkills.total(player, skill);
            double into = skill.xp.xpIntoLevel(total);
            double needed = skill.xp.xpForNextLevel(total);
            String line = String.format(Locale.ROOT, "  %-12s %5d   %,.0f / %,.0f to next",
                    skill.displayName, level, into, needed);
            tell(player, line);
        }
        return registry.all().size();
    }

    private static int describe(CommandContext<CommandSourceStack> context, SkillRegistry registry)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String name = StringArgument.getString(context, "skill");

        Optional<SkillDefinition> found = PlayerSkills.resolve(registry, name);
        if (found.isEmpty()) {
            tellFailure(player, "No skill called '" + name + "'");
            return 0;
        }

        SkillDefinition skill = found.get();
        int level = PlayerSkills.level(player, skill);
        tell(player, skill.displayName + " \u2014 level " + level);
        tell(player, "  " + skill.description);

        for (Perk perk : skill.perks) {
            double value = perk.valueAt(level);
            String shown;
            if (perk.isLocked(level)) {
                shown = "locked until level " + perk.unlockedAt;
            } else if (Double.isNaN(value)) {
                shown = "on";
            } else {
                shown = String.format(Locale.ROOT, "%.2f %s", value, perk.unit);
            }
            if (!Perks.isBuilt(skill.id, perk.id)) {
                shown = shown + "  (not built yet)";
            }
            String line = String.format(Locale.ROOT, "  %-20s %s", perk.name, shown);
            tell(player, line);
        }

        skill.activeAbility().ifPresent(ability -> {
            String shown = level < ability.unlockedAt()
                    ? "locked until level " + ability.unlockedAt()
                    : ability.durationSeconds(level) + "s window, "
                            + ability.cooldownSeconds() + "s cooldown";
            if (!Perks.isBuiltAbility(skill.id, ability.id())) {
                shown = shown + "  (not built yet)";
            }
            String line = String.format(Locale.ROOT, "  %-20s %s", ability.name(), shown);
            tell(player, line);
        });

        for (Milestone milestone : skill.milestonesAt(level)) {
            tell(player, "  [unlocked] " + milestone.name());
        }
        skill.nextMilestone(level).ifPresent(next ->
                tell(player, "  Next: " + next.name() + " at level " + next.level()));

        return level;
    }

    /**
     * Reports whether this player has the progress line turned on.
     *
     * <p>Kept to literals rather than a true/false argument, because a literal needs none of
     * the argument wrapping that 26.x insists on and it tab-completes by itself.
     */
    private static int showDisplay(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        boolean on = ProgressHud.isShowing(player);
        tell(player, on
                ? "Your progress line is on. Turn it off with /skills display off"
                : "Your progress line is off. Turn it on with /skills display on");
        return on ? 1 : 0;
    }

    /**
     * Reports whether this player is watching what their hits pay.
     *
     * <p>Six perks reshape a blow and were built to be indistinguishable from an ordinary one, so
     * none of them can be told apart by eye. This prints every perk that was considered on each
     * hit, the chance it was rolled against and what it did, which is the only way to tell a perk
     * that never fires from a perk that is merely rare.
     */
    private static int showHits(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        boolean on = PerkLog.watching(player);
        tell(player, on
                ? "Hit readout is on. Turn it off with /skills hits off"
                : "Hit readout is off. Turn it on with /skills hits on");
        return on ? 1 : 0;
    }

    private static int setHits(CommandContext<CommandSourceStack> context, boolean on)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        PerkLog.setWatching(player, on);
        tell(player, on
                ? "Hit readout on. Every hit you deal or take will say what each perk did."
                : "Hit readout off.");
        return on ? 1 : 0;
    }

    private static int setDisplay(CommandContext<CommandSourceStack> context, boolean show)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ProgressHud.setShowing(player, show);
        tell(player, show
                ? "Progress line on."
                : "Progress line off.");
        return show ? 1 : 0;
    }

    private static int setLevel(CommandContext<CommandSourceStack> context, SkillRegistry registry)
            throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        String name = StringArgument.getString(context, "skill");
        int level = IntegerArgument.getInteger(context, "level");

        Optional<SkillDefinition> found = PlayerSkills.resolve(registry, name);
        if (found.isEmpty()) {
            context.getSource().sendFailure(Component.literal("No skill called '" + name + "'"));
            return 0;
        }

        SkillDefinition skill = found.get();
        PlayerSkills.setLevel(target, skill, level);
        context.getSource().sendSuccess(() -> Component.literal(
                target.getName().getString() + " is now " + skill.displayName
                        + " level " + level), true);
        return level;
    }

    private static int addXp(CommandContext<CommandSourceStack> context, SkillRegistry registry)
            throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        String name = StringArgument.getString(context, "skill");
        double amount = DoubleArgument.getDouble(context, "xp");

        Optional<SkillDefinition> found = PlayerSkills.resolve(registry, name);
        if (found.isEmpty()) {
            context.getSource().sendFailure(Component.literal("No skill called '" + name + "'"));
            return 0;
        }

        SkillDefinition skill = found.get();
        int level = PlayerSkills.award(target, skill, amount);
        context.getSource().sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "%s gained %,.0f %s experience and is now level %d",
                target.getName().getString(), amount, skill.displayName, level)), true);
        return level;
    }

    /**
     * Suggests block names as the player types, matching either the bare name or the full one.
     *
     * <p>Wrapped as server-only for the same reason the skill names are: 26.x insists on being
     * able to tell the client how a node's suggestions are produced.
     *
     * <p>Capped, because there are over a thousand blocks and a player who has typed nothing does
     * not want all of them. Anyone who knows the name they want will have typed enough of it.
     */
    private static SuggestionProvider<CommandSourceStack> blockNames() {
        return SuggestionProviders.serverOnly((server, context, builder) -> {
            String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
            int offered = 0;
            for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
                if (offered >= 100) {
                    break;
                }
                if (id.getPath().startsWith(typed) || id.toString().startsWith(typed)) {
                    builder.suggest(id.getPath());
                    offered++;
                }
            }
            return builder.buildFuture();
        });
    }

    private static int tailingsList(CommandContext<CommandSourceStack> context, Tailings tailings)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        for (String line : tailings.describe(player)) {
            tell(player, line);
        }
        return 1;
    }

    private static int tailingsSwitch(CommandContext<CommandSourceStack> context,
                                      Tailings tailings, boolean on)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        for (String line : tailings.setOn(player, on)) {
            tell(player, line);
        }
        return on ? 1 : 0;
    }

    private static int tailingsAdd(CommandContext<CommandSourceStack> context, Tailings tailings)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String block = StringArgument.getString(context, "block");
        for (String line : tailings.add(player, block)) {
            tell(player, line);
        }
        return 1;
    }

    private static int tailingsRemove(CommandContext<CommandSourceStack> context,
                                      Tailings tailings)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String block = StringArgument.getString(context, "block");
        for (String line : tailings.remove(player, block)) {
            tell(player, line);
        }
        return 1;
    }

    private static int tailingsClear(CommandContext<CommandSourceStack> context, Tailings tailings)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        for (String line : tailings.clear(player)) {
            tell(player, line);
        }
        return 1;
    }
}
