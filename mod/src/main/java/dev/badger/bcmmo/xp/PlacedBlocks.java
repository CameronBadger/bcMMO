package dev.badger.bcmmo.xp;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Remembers where blocks were put, so that breaking your own wall earns nothing.
 *
 * <p>This replaces a first pass that had three faults, all of them now gone.
 *
 * <ol>
 *   <li><b>It used to guess.</b> Fabric has no "a block was placed" event, so the old version
 *       marked the spot a player aimed a block item at and hoped. A click that placed nothing -
 *       against a chest, into a full space, with the wrong face - still left a mark, and breaking
 *       that spot later silently paid nothing. The mark is now written by the game's own
 *       placement code, after it has already succeeded, so a mark means a block really went
 *       in.</li>
 *   <li><b>It forgot everything on restart.</b> A wall built on Monday paid full experience on
 *       Tuesday. The marks now ride the chunk they belong to and are saved with it.</li>
 *   <li><b>It leaked.</b> Every mark ever made sat in one set per dimension for the life of the
 *       server, whether or not that part of the world was still loaded. A chunk's marks now
 *       unload with the chunk, and a chunk nobody has built in stores nothing at all.</li>
 * </ol>
 *
 * <p>Positions are kept whole rather than packed down to the twelve bits a chunk-local position
 * would need. Packing would save perhaps half the bytes on disk and would add a decode step that
 * could be wrong, and a wrong decode here means a player's real mining quietly paying nothing.
 */
public final class PlacedBlocks {

    public static final Identifier ATTACHMENT_ID =
            // Still mcmmo_fabric after the rename to bcMMO: this string is in every save
            // file, and changing it would hide saved data rather than rename it.
            Identifier.fromNamespaceAndPath("mcmmo_fabric", "placed_blocks");

    private static AttachmentType<Marks> attachment;

    private PlacedBlocks() {
    }

    /**
     * What one chunk remembers.
     *
     * <p>Deliberately not a record. The set inside is mutated in place, because a player laying a
     * floor places hundreds of blocks in a row and copying the whole set each time would turn a
     * building session into a stutter. Every change is followed by putting the same instance back
     * on the chunk, which is what tells the game the chunk needs saving again.
     */
    public static final class Marks {
        private final Set<Long> positions;

        private Marks(Set<Long> positions) {
            this.positions = positions;
        }

        public static final Codec<Marks> CODEC = Codec.LONG.listOf().xmap(
                stored -> new Marks(new HashSet<>(stored)),
                marks -> List.copyOf(marks.positions));

        static Marks empty() {
            return new Marks(new HashSet<>());
        }

        boolean isEmpty() {
            return positions.isEmpty();
        }
    }

    /** Called once, as the mod starts, before any world exists. */
    public static void register() {
        attachment = AttachmentRegistry.<Marks>create(ATTACHMENT_ID,
                builder -> builder
                        .persistent(Marks.CODEC)
                        .initializer(Marks::empty));
    }

    /**
     * The chunk holding this position, as something attachments can be hung on.
     *
     * <p>The cast is the one unchecked step in this class. Chunks are made attachment targets by
     * the attachment API's own mixins rather than by an interface the compiler can see, so this
     * cannot be checked at build time; it is checked at run time on the first block anybody
     * places, which is early and loud.
     */
    private static AttachmentTarget chunkOf(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        return (AttachmentTarget) chunk;
    }

    /** Records that a block really was placed here. */
    public static void mark(Level level, BlockPos pos) {
        if (attachment == null || level.isClientSide()) {
            return;
        }
        AttachmentTarget chunk = chunkOf(level, pos);
        Marks marks = chunk.getAttachedOrCreate(attachment);
        if (marks.positions.add(pos.asLong())) {
            chunk.setAttached(attachment, marks);
        }
    }

    /**
     * Clears the mark and says whether there was one.
     *
     * <p>Asked on every block every player breaks, so it answers without touching the chunk at all
     * when that chunk has never been built in, which is almost every chunk.
     */
    public static boolean consume(Level level, BlockPos pos) {
        if (attachment == null || level.isClientSide()) {
            return false;
        }
        AttachmentTarget chunk = chunkOf(level, pos);
        Marks marks = chunk.getAttached(attachment);
        if (marks == null || !marks.positions.remove(pos.asLong())) {
            return false;
        }
        if (marks.isEmpty()) {
            // A chunk that has been fully dug out again goes back to storing nothing.
            chunk.removeAttached(attachment);
        } else {
            chunk.setAttached(attachment, marks);
        }
        return true;
    }
}
