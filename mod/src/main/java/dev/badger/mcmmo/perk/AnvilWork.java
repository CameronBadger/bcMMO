package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import dev.badger.mcmmo.player.PlayerSkills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Smithing's two anvil jobs: Reforge and Disenchant.
 *
 * <p><b>Why they work the way they do.</b> A mod that only runs on the server cannot add a screen,
 * so there is no list of enchantments to click. What an anvil already has is two input slots, a
 * text box and a price, and that turns out to be enough: the piece goes in the left slot, a reagent
 * in the right, and the enchantment's own name is typed into the box that would otherwise rename
 * it. The reagent decides which job it is, and both combinations do nothing at all in a vanilla
 * anvil, so no ordinary anvil work is disturbed.
 *
 * <ul>
 *   <li><b>Disenchant</b>, piece plus a plain book: that one enchantment comes off and arrives in
 *       your pack as an enchanted book. Everything else on the piece stays, which is the whole
 *       difference between this and a grindstone.</li>
 *   <li><b>Reforge</b>, piece plus an amethyst shard: that one enchantment rises by one, holds, or
 *       falls by one. It never passes the enchantment's natural maximum and never destroys it.</li>
 * </ul>
 *
 * <p><b>The outcome is rolled when the result is taken, never when it is previewed.</b> An anvil
 * rebuilds its result every time a slot changes or a letter is typed, so rolling there would let a
 * player re-roll a bad outcome by retyping the name until they liked it. The preview says what is
 * being attempted and what the odds are, in the tooltip, and the dice are thrown once, on the way
 * out.
 *
 * <p>Every figure here - the price, the chance of rising, the chance of falling, and which item is
 * the reagent for which job - is named in the skill file.
 */
public final class AnvilWork {

    /** Which of the two jobs an anvil has been set up for. */
    public enum Kind {
        REFORGE,
        DISENCHANT
    }

    /** What the anvil is about to do, worked out from what is in it. */
    public record Job(Kind kind, Holder<Enchantment> enchantment, String name, int from, int to,
                      int cost) {
    }

    /** What the anvil should show and charge. */
    public record Preview(ItemStack result, int cost) {
    }

    private final SkillRegistry registry;

    public AnvilWork(SkillRegistry registry) {
        this.registry = registry;
    }

    // ---------------------------------------------------------------- what the anvil is doing

    /**
     * Works out which job this anvil is set up for, or null when it is in ordinary use.
     *
     * <p>Deliberately strict. Everything has to line up - the right reagent, a piece with
     * enchantments, a typed name that matches one of them, an unlocked perk - and anything less
     * leaves the anvil to behave exactly as it always has.
     */
    public Job jobFor(ServerPlayer player, ItemStack piece, ItemStack reagent, String typed) {
        if (piece.isEmpty() || reagent.isEmpty() || typed == null || typed.isBlank()) {
            return null;
        }
        if (!Perks.earns(player)) {
            return null;
        }
        SkillDefinition smithing = registry.get("smithing").orElse(null);
        if (smithing == null) {
            return null;
        }
        double level = PlayerSkills.level(player, smithing);

        ItemEnchantments on = EnchantmentHelper.getEnchantmentsForCrafting(piece);
        if (on.isEmpty()) {
            return null;
        }
        Holder<Enchantment> chosen = named(on, typed);
        if (chosen == null) {
            return null;
        }
        int have = on.getLevel(chosen);
        if (have <= 0) {
            return null;
        }
        String id = chosen.getRegisteredName();

        Perk disenchant = smithing.perk("disenchant").orElse(null);
        if (disenchant != null && !disenchant.isLocked(level)
                && isReagent(reagent, disenchant)) {
            int perLevel = (int) Math.max(1.0, Perks.value(player, smithing, "disenchant"));
            return new Job(Kind.DISENCHANT, chosen, id, have, have, perLevel * have);
        }

        Perk reforge = smithing.perk("reforge").orElse(null);
        if (reforge != null && !reforge.isLocked(level) && isReagent(reagent, reforge)) {
            int most = chosen.value().getMaxLevel();
            if (have >= most) {
                // Nothing to rise to, and a job that can only lose is not a job.
                return null;
            }
            int target = have + 1;
            int perLevel = (int) Math.max(1.0, reforge.extra("levels_per_target_level", 3.0));
            return new Job(Kind.REFORGE, chosen, id, have, target, perLevel * target);
        }
        return null;
    }

    // ---------------------------------------------------------------- the preview

    /**
     * The piece as the anvil should show it, with the job written into its tooltip.
     *
     * <p>Lore rather than a message, because the tooltip is the one place a player is already
     * looking when they are deciding whether to pay. It is stripped again the moment the result is
     * taken, so nothing permanent is written onto the piece.
     */
    public Preview preview(ServerPlayer player, ItemStack piece, Job job) {
        ItemStack shown = piece.copy();
        List<Component> lore;

        if (job.kind() == Kind.DISENCHANT) {
            remove(player, shown, job.enchantment());
            lore = List.of(
                    line("Disenchant", ChatFormatting.AQUA),
                    line("  " + pretty(job.name()) + " " + roman(job.from())
                            + " comes off, onto a book", ChatFormatting.GRAY),
                    line("  The rest of the piece is untouched", ChatFormatting.DARK_GRAY));
        } else {
            double rise = riseChance(player);
            double fall = fallChance(player);
            lore = List.of(
                    line("Reforge", ChatFormatting.GOLD),
                    line("  " + pretty(job.name()) + " " + roman(job.from()) + " \u2192 "
                            + roman(job.to()), ChatFormatting.GRAY),
                    line("  " + Math.round(rise) + "% rises, " + Math.round(fall) + "% falls, "
                            + Math.round(100.0 - rise - fall) + "% holds", ChatFormatting.GRAY),
                    line("  Rolled when you take it, not now", ChatFormatting.DARK_GRAY));
        }

        shown.set(DataComponents.LORE, new ItemLore(lore));
        return new Preview(shown, Math.max(1, job.cost()));
    }

    // ---------------------------------------------------------------- the result

    /**
     * Turns the preview the player is now holding into the real thing.
     *
     * <p>The stack handed in is the very stack in the player's hands, so changing it changes what
     * they walked away with. The levels have already been taken by the anvil's own code, from the
     * price this class quoted.
     */
    public void apply(ServerPlayer player, ItemStack taken, Job job) {
        if (taken.isEmpty()) {
            return;
        }
        taken.remove(DataComponents.LORE);

        if (job.kind() == Kind.DISENCHANT) {
            ItemStack book = EnchantmentHelper.createBook(
                    new EnchantmentInstance(job.enchantment(), job.from()));
            PerkLog.note(player, "Disenchant pulled " + job.name() + " " + job.from()
                    + " for " + job.cost() + " levels");
            Feedback.disenchanted(player);
            if (!player.getInventory().add(book) && !book.isEmpty()
                    && player.level() instanceof ServerLevel level) {
                // No room in the pack, so it lands at the anvil rather than being lost.
                Block.popResource(level, player.blockPosition(), book);
            }
            player.sendSystemMessage(Component.literal("Disenchanted ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(pretty(job.name()) + " " + roman(job.from()))
                            .withStyle(ChatFormatting.WHITE)));
            return;
        }

        double rise = riseChance(player);
        double fall = fallChance(player);
        double roll = player.getRandom().nextDouble() * 100.0;

        int became;
        if (roll < rise) {
            became = job.to();
        } else if (roll < rise + fall) {
            became = Math.max(1, job.from() - 1);
        } else {
            became = job.from();
        }

        if (became != job.from()) {
            Enchantments.setOn(player, taken, job.name(), became);
        }
        PerkLog.note(player, "Reforge " + job.name() + " " + job.from() + " -> " + became
                + " for " + job.cost() + " levels");
        Feedback.reforged(player, became - job.from());
        player.sendSystemMessage(Component.literal(
                        pretty(job.name()) + " " + roman(job.from()) + " \u2192 " + roman(became))
                .withStyle(became > job.from() ? ChatFormatting.GREEN
                        : became < job.from() ? ChatFormatting.RED : ChatFormatting.GRAY));
    }

    // ---------------------------------------------------------------- the figures

    /** The chance an enchantment rises, as the perk's own curve gives it. */
    private double riseChance(ServerPlayer player) {
        SkillDefinition smithing = registry.get("smithing").orElse(null);
        return smithing == null ? 0.0 : Perks.value(player, smithing, "reforge");
    }

    /**
     * The chance it falls, which declines as the skill grows.
     *
     * <p>Two plain numbers rather than a curve, because every curve shape in these files only ever
     * climbs, and this one has to fall. It is a straight line from the first figure at level zero
     * to the second at level 1000, and it stays at the second figure above that.
     */
    private double fallChance(ServerPlayer player) {
        SkillDefinition smithing = registry.get("smithing").orElse(null);
        if (smithing == null) {
            return 0.0;
        }
        Perk perk = smithing.perk("reforge").orElse(null);
        if (perk == null) {
            return 0.0;
        }
        double atZero = perk.extra("fall_chance_at_zero", 40.0);
        double atThousand = perk.extra("fall_chance_at_1000", 5.0);
        double level = Math.min(1000.0, PlayerSkills.level(player, smithing));
        return atZero + (atThousand - atZero) * level / 1000.0;
    }

    private boolean isReagent(ItemStack stack, Perk perk) {
        String wanted = perk.textOf("reagent", "");
        if (wanted.isEmpty()) {
            return false;
        }
        return wanted.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    /**
     * Which of the piece's enchantments the typed name refers to.
     *
     * <p>Spaces, capitals and the namespace are all forgiven, so "Fire Aspect", "fire_aspect" and
     * "minecraft:fire_aspect" are the same request. Only enchantments actually on the piece are
     * considered, so a typo matches nothing and the anvil goes back to renaming.
     */
    private Holder<Enchantment> named(ItemEnchantments on, String typed) {
        String wanted = typed.trim().toLowerCase().replace(' ', '_');
        for (Holder<Enchantment> held : on.keySet()) {
            String id = held.getRegisteredName();
            String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
            if (wanted.equals(id) || wanted.equals(path)) {
                return held;
            }
        }
        return null;
    }

    private void remove(ServerPlayer player, ItemStack stack, Holder<Enchantment> gone) {
        String id = gone.getRegisteredName();
        EnchantmentHelper.updateEnchantments(stack, mutable ->
                mutable.removeIf(held -> id.equals(held.getRegisteredName())));
    }

    private static Component line(String text, ChatFormatting colour) {
        return Component.literal(text).withStyle(colour);
    }

    private static String pretty(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        return path.replace('_', ' ');
    }

    /** Enchantment levels are written in Roman numerals everywhere else in the game. */
    private static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            default -> String.valueOf(level);
        };
    }
}
