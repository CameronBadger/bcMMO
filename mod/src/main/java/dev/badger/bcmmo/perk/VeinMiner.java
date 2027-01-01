package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.player.PlayerSkills;
import dev.badger.bcmmo.xp.BlockBreakXp;
import dev.badger.bcmmo.xp.PlacedBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Mining's Vein Miner: one swing takes the whole connected vein.
 *
 * <p>This is the perk the whole skill is built around. On a server with every material already
 * stockpiled, mining is not short of ore; it is short of patience. Taking a vein in one swing
 * deletes the chore without changing what the vein is worth, which is the design rule for every
 * perk here.
 *
 * <p>Only ore counts, and only the <em>same</em> ore. A copper vein next to an iron vein stays two
 * veins, because the alternative is one swing clearing a cave wall, and the connectivity search
 * runs through all twenty-six neighbours rather than six faces, so a vein that turns a corner is
 * still one vein.
 *
 * <p>Each block pays its experience exactly as if it had been mined by hand, placed blocks
 * included, which is to say placed blocks pay nothing. Mining your own wall back out of the world
 * is not mining, however many blocks one swing takes.
 */
public final class VeinMiner {
    private final SkillRegistry registry;
    private final BlockBreakXp blockBreakXp;

    public VeinMiner(SkillRegistry registry, BlockBreakXp blockBreakXp) {
        this.registry = registry;
        this.blockBreakXp = blockBreakXp;
    }

    public void onBlockBroken(ServerLevel level, ServerPlayer player, BlockPos pos,
                              BlockState state, boolean wasPlaced) {
        if (wasPlaced || !Perks.earns(player) || BlockSweep.isRunning()) {
            return;
        }

        SkillDefinition mining = registry.get("mining").orElse(null);
        if (mining == null) {
            return;
        }
        Perk perk = mining.perk("vein_miner").orElse(null);
        if (perk == null) {
            return;
        }

        int skillLevel = PlayerSkills.level(player, mining);
        if (perk.isLocked(skillLevel) || !isOre(perk, state)) {
            return;
        }

        int limit = (int) Math.floor(perk.valueAt(skillLevel));
        if (limit <= 0) {
            return;
        }

        Block wanted = state.getBlock();
        int taken = BlockSweep.sweep(level, player, pos,
                swept -> swept.getBlock() == wanted,
                limit,
                (takenPos, takenState) -> {
                    // Each block is paid for exactly as a hand-mined one would be, which includes
                    // paying nothing at all for a block this player put there.
                    boolean placed = PlacedBlocks.consume(level, takenPos);
                    blockBreakXp.onBlockBroken(level, player, takenPos, takenState, placed);
                });

        if (taken > 0) {
            PerkLog.note(player, "Vein Miner took " + taken + " more, limit " + limit);
            Feedback.veinTaken(player, taken);
        }
    }

    /**
     * Whether this block is one the perk is allowed to follow.
     *
     * <p>The list comes from the data and mixes tag names with plain ids, so both are understood
     * here: anything starting with {@code #} is asked of the block's tags, and the rest are
     * compared by registry name.
     */
    private static boolean isOre(Perk perk, BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (perk.excludes.contains(id)) {
            return false;
        }

        for (String entry : perk.appliesTo) {
            if (entry.startsWith("#")) {
                Identifier tag = Identifier.tryParse(entry.substring(1));
                if (tag != null && state.is(TagKey.create(Registries.BLOCK, tag), s -> true)) {
                    return true;
                }
            } else if (entry.equals(id)) {
                return true;
            }
        }
        return false;
    }
}
