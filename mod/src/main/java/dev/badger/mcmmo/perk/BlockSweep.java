package dev.badger.mcmmo.perk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Taking a connected run of blocks in one swing.
 *
 * <p>Shared by everything that breaks more than the block it was pointed at: Vein Miner takes a
 * whole ore vein, Tree Feller a whole tree. The rules that make those safe are the same rules, so
 * they live here once rather than twice.
 *
 * <p>Three of those rules matter more than the rest:
 *
 * <ul>
 *   <li><b>The blocks are taken the way the player would have taken them.</b> Each one goes
 *       through the game's own {@code playerDestroy}, with the tool actually held, so Fortune and
 *       Silk Touch apply, the experience orbs an ore owes still appear, and the statistics still
 *       count. Removing the block and dropping its loot by hand would quietly lose all three.</li>
 *   <li><b>The tool is never destroyed by it.</b> The sweep stops with one point of durability
 *       left, because losing a pickaxe to a perk the player did not ask for on this swing is
 *       worse than taking a smaller vein.</li>
 *   <li><b>A sweep cannot start a sweep.</b> Breaking a block this way does not raise the event
 *       that brought us here, but the flag makes that a guarantee rather than an assumption.</li>
 * </ul>
 *
 * <p>Connectivity is all twenty-six neighbours, not the six faces. Ore veins and tree branches
 * both run diagonally, and a vein miner that stops at a corner feels broken rather than careful.
 */
public final class BlockSweep {
    /** How far from the first block the search will reach, as a safety net under the count. */
    private static final int MAX_RADIUS = 24;

    private static boolean running;

    private BlockSweep() {
    }

    /** True while a sweep is in progress, so nothing can set off another one. */
    public static boolean isRunning() {
        return running;
    }

    /**
     * Takes up to {@code limit} further blocks connected to {@code origin}.
     *
     * @param matches which blocks belong to this run; the origin is assumed to match already
     * @param onTaken called for each block taken, before it is gone, so the caller can pay for it
     * @return how many extra blocks were taken, not counting the origin
     */
    public static int sweep(ServerLevel level, ServerPlayer player, BlockPos origin,
                            Predicate<BlockState> matches, int limit,
                            BiConsumer<BlockPos, BlockState> onTaken) {
        if (running || limit <= 0) {
            return 0;
        }

        running = true;
        try {
            Set<BlockPos> seen = new HashSet<>();
            Deque<BlockPos> queue = new ArrayDeque<>();
            seen.add(origin.immutable());
            queue.add(origin.immutable());

            int taken = 0;
            while (!queue.isEmpty() && taken < limit) {
                BlockPos from = queue.poll();

                for (BlockPos next : neighbours(from)) {
                    if (taken >= limit) {
                        break;
                    }
                    if (!seen.add(next) || origin.distManhattan(next) > MAX_RADIUS) {
                        continue;
                    }

                    BlockState state = level.getBlockState(next);
                    if (!matches.test(state)) {
                        continue;
                    }
                    if (toolIsNearlySpent(player)) {
                        return taken;
                    }

                    onTaken.accept(next, state);
                    take(level, player, next, state);
                    taken++;
                    queue.add(next);
                }
            }
            return taken;
        } finally {
            running = false;
        }
    }

    /** All twenty-six blocks touching this one, corners included. */
    private static Iterable<BlockPos> neighbours(BlockPos centre) {
        Set<BlockPos> around = new HashSet<>(26);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 || dy != 0 || dz != 0) {
                        around.add(centre.offset(dx, dy, dz));
                    }
                }
            }
        }
        return around;
    }

    /**
     * Breaks one block exactly as the player breaking it by hand would.
     *
     * <p>The order is the game's own: tell the block it is about to go, take it out of the world,
     * then let it hand out its drops, its experience and its statistics with the real tool.
     */
    private static void take(ServerLevel level, ServerPlayer player, BlockPos pos,
                             BlockState state) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        ItemStack tool = player.getMainHandItem();

        state.getBlock().playerWillDestroy(level, pos, state, player);
        if (!level.removeBlock(pos, false)) {
            return;
        }
        state.getBlock().playerDestroy(level, player, pos, state, blockEntity, tool);

        if (tool.isDamageableItem()) {
            tool.hurtAndBreak(1, level, player, broken -> { });
        }
    }

    /** Whether one more block would be the one that snaps the tool. */
    private static boolean toolIsNearlySpent(ServerPlayer player) {
        ItemStack tool = player.getMainHandItem();
        return tool.isDamageableItem()
                && tool.getMaxDamage() - tool.getDamageValue() <= 1;
    }
}
