package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.data.TreasureTable;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.player.PlayerSkills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * Archaeology and Treasure Hunter: the two perks that find things that are not drops.
 *
 * <p>Both read the same table and differ only in how often they roll on it. Digging is the fastest
 * block-breaking in the game, so Archaeology's chance is a fraction of a percent; a cast takes
 * fifteen seconds, so Treasure Hunter's is a quarter at its best. Both work out to about one relic
 * every four or five hours, which is what sharing a table is for.
 *
 * <p>Nothing here invents a figure or an item. The chances are the perks' own ranks and the items
 * are the table's, so retuning either is a change to a file rather than to this class.
 */
public final class Treasure {

    private final SkillRegistry registry;
    private final TreasureTable table;

    public Treasure(SkillRegistry registry, TreasureTable table) {
        this.registry = registry;
        this.table = table;
    }

    /** A dug block: Excavation's Archaeology. */
    public void dug(ServerLevel level, ServerPlayer digger, BlockPos pos, BlockState state) {
        if (table.isEmpty() || !Perks.earns(digger)) {
            return;
        }
        SkillDefinition excavation = registry.get("excavation").orElse(null);
        if (excavation == null) {
            return;
        }
        // Only what excavation itself pays for. A dug block the skill does not know is not digging.
        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (!excavation.xp.sources.containsKey(blockId)) {
            return;
        }

        Perk perk = excavation.perk("archaeology").orElse(null);
        if (perk == null) {
            return;
        }
        double chance = Perks.value(digger, excavation, "archaeology");
        if (Perks.times(chance, false, digger.getRandom()) <= 0) {
            return;
        }

        Optional<ItemStack> find = rollOne(digger);
        if (find.isEmpty()) {
            return;
        }
        announce(digger, find.get());
        Block.popResource(level, pos, find.get());
    }

    /**
     * A catch on a rod: Fishing's Treasure Hunter.
     *
     * <p>The find goes straight into the angler's pack rather than onto the hook, because the hook
     * is already carrying the catch and the game gives no room for a second item on it.
     */
    public void caught(ServerPlayer angler, ItemStack catchStack) {
        if (table.isEmpty() || !Perks.earns(angler) || catchStack.isEmpty()) {
            return;
        }
        SkillDefinition fishing = registry.get("fishing").orElse(null);
        if (fishing == null) {
            return;
        }
        Perk perk = fishing.perk("treasure_hunter").orElse(null);
        if (perk == null) {
            return;
        }
        double chance = Perks.value(angler, fishing, "treasure_hunter");
        if (Perks.times(chance, false, angler.getRandom()) <= 0) {
            return;
        }

        Optional<ItemStack> book = magicHunterBook(angler, fishing);
        Optional<ItemStack> find = book.isPresent() ? book : rollOne(angler);
        if (find.isEmpty()) {
            return;
        }
        if (book.isPresent()) {
            announceBook(angler, find.get());
        } else {
            announce(angler, find.get());
        }
        if (!angler.getInventory().add(find.get()) && !find.get().isEmpty()
                && angler.level() instanceof ServerLevel level) {
            // No room in the pack, so it lands at the angler's feet rather than being lost.
            Block.popResource(level, angler.blockPosition(), find.get());
        }
    }

    /**
     * Fishing's Magic Hunter: a share of finds come up as an enchanted book instead.
     *
     * <p>Instead, not as well. Treasure Hunter decides how often a find happens and this only
     * decides what it turns out to be, so a fifth of finds becoming books also means a fifth fewer
     * rolls on the relic tier. That is the trade, and it is meant to be felt rather than hidden.
     *
     * <p>The book is rolled exactly the way an enchanting table rolls one, at a cost the data
     * names, so nothing here decides how good it is. A book accepts every enchantment in the game,
     * treasure ones included, which is the same rule the game's own fishing table plays by.
     *
     * <p>An empty answer means the find should come off the table after all, which also covers the
     * case where the roll produced no enchantment at all: a plain book is not a find.
     */
    private Optional<ItemStack> magicHunterBook(ServerPlayer angler, SkillDefinition fishing) {
        Perk perk = fishing.perk("magic_hunter").orElse(null);
        if (perk == null || perk.isLocked(PlayerSkills.level(angler, fishing))) {
            return Optional.empty();
        }
        if (!(angler.level() instanceof ServerLevel level)) {
            return Optional.empty();
        }
        double share = Perks.value(angler, fishing, "magic_hunter");
        if (Perks.times(share, false, angler.getRandom()) <= 0) {
            PerkLog.note(angler, "Magic Hunter " + PerkLog.chance(share) + " no");
            return Optional.empty();
        }

        double power = perk.extra("enchant_power", 24.0);
        ItemStack book = EnchantmentHelper.enchantItem(angler.getRandom(),
                new ItemStack(Items.BOOK), (int) power, level.registryAccess(), Optional.empty());
        if (!book.isEnchanted()) {
            PerkLog.note(angler, "Magic Hunter rolled nothing, so the table decides");
            return Optional.empty();
        }
        PerkLog.note(angler, "Magic Hunter " + PerkLog.chance(share) + " book at power "
                + (int) power);
        return Optional.of(book);
    }

    /**
     * Says that the find was a book, and what is written in it.
     *
     * <p>Kept apart from the table's own announcement because a book belongs to no tier: calling it
     * a relic would be a lie and calling it common would be worse.
     */
    private void announceBook(ServerPlayer angler, ItemStack book) {
        Feedback.magicFound(angler);
        angler.sendSystemMessage(Component.literal("Magic Hunter: ")
                .withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(book.getHoverName().copy().withStyle(ChatFormatting.WHITE)));
    }

    /** One roll on the table, turned into a real item this world actually has. */
    private Optional<ItemStack> rollOne(ServerPlayer finder) {
        Optional<String> rolled = table.roll(finder.getRandom());
        if (rolled.isEmpty()) {
            return Optional.empty();
        }
        Identifier id = Identifier.tryParse(rolled.get());
        if (id == null) {
            return Optional.empty();
        }
        Optional<Item> item = BuiltInRegistries.ITEM.getOptional(id);
        return item.map(ItemStack::new);
    }

    /**
     * Says what was found and which band it came from.
     *
     * <p>The tier is named because that is the whole shape of the table: a player who is told
     * "relic" learns in one word that what they are holding is not something they can go and farm.
     */
    private void announce(ServerPlayer finder, ItemStack found) {
        String itemId = BuiltInRegistries.ITEM.getKey(found.getItem()).toString();
        String tier = table.tierOf(itemId).map(TreasureTable.Tier::name).orElse("Find");
        boolean rare = "Relic".equals(tier) || "Trophy".equals(tier);

        PerkLog.note(finder, "Treasure: " + tier + ", " + itemId);
        Feedback.treasureFound(finder, rare);
        finder.sendSystemMessage(Component.literal(tier + ": ")
                .withStyle(rare ? ChatFormatting.GOLD : ChatFormatting.GRAY)
                .append(found.getHoverName().copy().withStyle(
                        rare ? ChatFormatting.YELLOW : ChatFormatting.WHITE)));
    }
}
