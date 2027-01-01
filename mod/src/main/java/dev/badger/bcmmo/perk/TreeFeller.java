package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Ability;
import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.player.PlayerSkills;
import dev.badger.bcmmo.xp.PlacedBlocks;
import dev.badger.bcmmo.xp.BlockBreakXp;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Woodcutting's Tree Feller: one swing takes the whole tree.
 *
 * <p>Stands on the same block sweep as Vein Miner, so a felled log is taken exactly as a
 * hand-broken one would be: the real tool, so Silk Touch and Fortune still apply, the tool's
 * durability still spent per block, and woodcutting paid for every log at the same rate.
 *
 * <p>How many logs it may take is the one place this mod improves on mcMMO, which uses a flat
 * thousand from a config file. Here it is a curve in the skill file, read through the same
 * evaluator a perk uses, with a hard stop where the server would visibly stall.
 *
 * <p>Only logs are taken. Leaves are left to decay on their own, which they do, because taking
 * them as well would triple the block count for no gain a player would notice.
 */
public final class TreeFeller {
    private final SkillRegistry registry;
    private final AbilityEngine engine;
    private final BlockBreakXp blockBreakXp;

    public TreeFeller(SkillRegistry registry, AbilityEngine engine, BlockBreakXp blockBreakXp) {
        this.registry = registry;
        this.engine = engine;
        this.blockBreakXp = blockBreakXp;
    }

    /**
     * A log broken while armed, or during an open window, fells its tree.
     *
     * <p>Breaking a log is what spends the arm, which is also how an axe that armed both this and
     * Skull Splitter resolves: whichever the player does first takes it.
     */
    public int onBlockBroken(ServerLevel level, ServerPlayer player, BlockPos pos,
                              BlockState state, boolean wasPlaced) {
        if (wasPlaced || !Perks.earns(player) || BlockSweep.isRunning()) {
            return 0;
        }
        if (!state.is(BlockTags.LOGS, s -> true)) {
            return 0;
        }

        SkillDefinition woodcutting = registry.get("woodcutting").orElse(null);
        Ability ability = woodcutting == null ? null : woodcutting.activeAbility().orElse(null);
        if (ability == null) {
            return 0;
        }

        // Either the window is already open, or this very log is what opens it.
        if (!engine.isActive(player, "woodcutting") && engine.spend(player, "woodcutting") <= 0) {
            return 0;
        }

        Perk budget = ability.blockBudget();
        if (budget == null) {
            return 0;
        }
        int limit = (int) Math.floor(budget.valueAt(PlayerSkills.level(player, woodcutting)));
        if (limit <= 0) {
            return 0;
        }

        int taken = BlockSweep.sweep(level, player, pos,
                swept -> swept.is(BlockTags.LOGS, s -> true),
                limit,
                (takenPos, takenState) -> {
                    boolean placed = PlacedBlocks.consume(level, takenPos);
                    blockBreakXp.onBlockBroken(level, player, takenPos, takenState, placed);
                });

        if (taken > 0) {
            PerkLog.note(player, "Tree Feller took " + taken + " logs, budget " + limit);
            Feedback.veinTaken(player, taken);
        }
        return taken;
    }
}
