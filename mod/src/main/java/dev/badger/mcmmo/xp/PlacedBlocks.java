package dev.badger.mcmmo.xp;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers where players put blocks, so that breaking your own wall earns nothing.
 *
 * <p><b>This is a first pass with two known limits, both deliberate.</b>
 *
 * <ol>
 *   <li>It records the spot a player aimed a block item at, because Fabric has no
 *       "a block was placed" event. A use that placed nothing still leaves a mark, which is
 *       cleared the first time that spot is broken.</li>
 *   <li>It is held in memory only, so a restart forgets every mark. Persisting it needs
 *       per-chunk storage and a mixin into block placement, which is its own piece of work.</li>
 * </ol>
 *
 * <p>Until both are fixed, {@code natural_blocks_only} is softer than the design intends. The
 * mod says so in the log at start-up rather than pretending otherwise.
 */
public final class PlacedBlocks {
    private static final Map<String, Set<Long>> BY_LEVEL = new ConcurrentHashMap<>();

    private PlacedBlocks() {
    }

    private static Set<Long> marks(Level level) {
        return BY_LEVEL.computeIfAbsent(
                level.dimension().identifier().toString(),
                key -> java.util.Collections.synchronizedSet(new HashSet<>()));
    }

    public static void mark(Level level, BlockPos pos) {
        marks(level).add(pos.asLong());
    }

    public static boolean isMarked(Level level, BlockPos pos) {
        return marks(level).contains(pos.asLong());
    }

    /** Clears the mark and says whether there was one. */
    public static boolean consume(Level level, BlockPos pos) {
        return marks(level).remove(pos.asLong());
    }

    public static int markCount(Level level) {
        return marks(level).size();
    }

    public static void clearAll() {
        BY_LEVEL.clear();
    }
}
