package dev.badger.mcmmo.perk;

import dev.badger.mcmmo.data.Perk;
import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import dev.badger.mcmmo.feedback.Feedback;
import dev.badger.mcmmo.player.PlayerSkills;
import dev.badger.mcmmo.xp.BlockBreakXp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Herbalism's Row Harvest: one break takes the whole run of ripe crop with it.
 *
 * <p>This is the perk that makes herbalism worth having on a server with farms. A hundred clicks
 * across a wheat field is not gameplay, it is typing; one click that takes the row is the same
 * harvest without the typing. Nothing about the yield changes, which is the rule every
 * chore-deleting perk here follows.
 *
 * <p>Only fully grown crops of the same kind are taken, so a bed where half the rows were sown
 * later is never flattened. Green Thumb then puts every one of them back, which is why the two
 * read as one mechanic in play even though they are two perks in the data.
 *
 * <p>The replanting happens after the sweep rather than during it. A crop put back mid-sweep is a
 * young crop sitting in the sweep's own path, and although the search would not match it, breaking
 * the block after replanting it would undo the work in the same tick.
 */
public final class RowHarvest {

    private final SkillRegistry registry;
    private final BlockBreakXp blockBreak;
    private final Replanting replanting;

    public RowHarvest(SkillRegistry registry, BlockBreakXp blockBreak, Replanting replanting) {
        this.registry = registry;
        this.blockBreak = blockBreak;
        this.replanting = replanting;
    }

    public void onBlockBroken(ServerLevel level, ServerPlayer farmer, BlockPos origin,
                              BlockState state, boolean wasPlaced) {
        if (BlockSweep.isRunning() || !Perks.earns(farmer)) {
            return;
        }
        if (!replanting.isRipeCrop(state)) {
            return;
        }

        SkillDefinition herbalism = registry.get("herbalism").orElse(null);
        if (herbalism == null) {
            return;
        }
        Perk perk = herbalism.perk("row_harvest").orElse(null);
        if (perk == null || perk.isLocked(PlayerSkills.level(farmer, herbalism))) {
            return;
        }
        int limit = (int) Perks.value(farmer, herbalism, "row_harvest");
        if (limit <= 0) {
            return;
        }

        String wanted = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        List<BlockPos> taken = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();

        int swept = BlockSweep.sweep(level, farmer, origin,
                swept2 -> wanted.equals(
                        BuiltInRegistries.BLOCK.getKey(swept2.getBlock()).toString())
                        && replanting.isRipeCrop(swept2),
                limit,
                (pos, each) -> {
                    blockBreak.onBlockBroken(level, farmer, pos, each, wasPlaced);
                    taken.add(pos.immutable());
                    states.add(each);
                });

        if (swept <= 0) {
            return;
        }

        PerkLog.note(farmer, "Row Harvest took " + swept + " more");
        Feedback.veinTaken(farmer, swept);

        // Now that the sweep is over and every one of them is air, put them back.
        replanting.harvested(level, farmer, origin, state);
        for (int i = 0; i < taken.size(); i++) {
            replanting.harvested(level, farmer, taken.get(i), states.get(i));
        }
    }
}
