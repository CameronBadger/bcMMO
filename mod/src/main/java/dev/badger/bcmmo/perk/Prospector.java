package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.player.PlayerSkills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mining's Prospector: breaking stone says, in words, what ore is within reach.
 *
 * <p>It is not x-ray and it is deliberately nothing like it. No block is highlighted, no position
 * is given and no direction is given. The report says which kinds of ore are nearby and how much
 * of each, and that is all, so a vein still has to be found by digging. What it answers is the
 * only question that actually wastes a player's time on a stocked server: is digging here worth
 * the minutes, or should I move on.
 *
 * <p>Nothing in the game tells a player this, which is why it is not a duplicate of anything.
 *
 * <p>Which blocks are stone and which are ore both come from the data. The stone list is the
 * perk's own applies-to list; the ores are whichever of the mining skill's own experience sources
 * are named as an ore, so adding a modded ore to the skill file adds it to the report too.
 */
public final class Prospector {

    /** When each player was last given a report, so a long dig is not a wall of text. */
    private static final Map<UUID, Long> LAST_REPORT = new HashMap<>();

    private final SkillRegistry registry;

    public Prospector(SkillRegistry registry) {
        this.registry = registry;
    }

    /** Forget every report, for when a world closes. */
    public static void clearAll() {
        LAST_REPORT.clear();
    }

    public void onBlockBroken(ServerLevel level, ServerPlayer player, BlockPos pos,
                              BlockState state) {
        if (!Perks.earns(player)) {
            return;
        }

        SkillDefinition mining = registry.get("mining").orElse(null);
        if (mining == null) {
            return;
        }
        Perk perk = mining.perk("prospector").orElse(null);
        if (perk == null) {
            return;
        }
        double radius = Perks.value(player, mining, "prospector");
        if (radius < 1.0 || !BlockMatch.matches(perk, state)) {
            return;
        }

        long cooldown = (long) perk.extra("cooldown_ticks", 0.0);
        long now = level.getGameTime();
        Long last = LAST_REPORT.get(player.getUUID());
        if (cooldown > 0L && last != null && now - last < cooldown) {
            return;
        }
        LAST_REPORT.put(player.getUUID(), now);

        Map<String, Integer> found = scan(level, pos, (int) radius, mining);
        if (found.isEmpty()) {
            PerkLog.note(player, "Prospector found nothing within " + (int) radius);
            player.sendSystemMessage(Component.literal(
                            "Prospector: nothing within " + (int) radius + " blocks.")
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        StringBuilder line = new StringBuilder("Prospector, within ")
                .append((int) radius).append(" blocks: ");
        boolean first = true;
        for (Map.Entry<String, Integer> entry : found.entrySet()) {
            if (!first) {
                line.append(", ");
            }
            line.append(entry.getValue()).append(" \u00d7 ").append(entry.getKey());
            first = false;
        }

        PerkLog.note(player, "Prospector reported " + found.size() + " kinds");
        Feedback.prospected(player);
        player.sendSystemMessage(Component.literal(line.toString())
                .withStyle(ChatFormatting.AQUA));
    }

    /**
     * Counts the ore within a cube of the given reach, by kind.
     *
     * <p>A cube rather than a sphere, because the corners cost nothing and a player digging a
     * tunnel thinks in blocks ahead rather than in distance. Chunks that are not loaded are
     * skipped rather than loaded, so a report never drags the world in behind it.
     */
    private Map<String, Integer> scan(ServerLevel level, BlockPos centre, int reach,
                                      SkillDefinition mining) {
        Map<String, Integer> found = new LinkedHashMap<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();

        for (int dx = -reach; dx <= reach; dx++) {
            for (int dy = -reach; dy <= reach; dy++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    at.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
                    if (!level.hasChunkAt(at)) {
                        continue;
                    }
                    String id = BuiltInRegistries.BLOCK
                            .getKey(level.getBlockState(at).getBlock()).toString();
                    if (!isOre(id, mining)) {
                        continue;
                    }
                    found.merge(prettyName(id), 1, Integer::sum);
                }
            }
        }
        return found;
    }

    /**
     * Whether a block counts as ore for the report.
     *
     * <p>It must be something the mining skill itself pays for, so the set of blocks is the data's
     * and not this class's, and it must be named as an ore. Ancient debris is the one ore the game
     * does not call an ore, so it is named here rather than guessed at.
     */
    private boolean isOre(String id, SkillDefinition mining) {
        if (!mining.xp.sources.containsKey(id)) {
            return false;
        }
        return id.endsWith("_ore") || id.equals("minecraft:ancient_debris");
    }

    /** "minecraft:deepslate_coal_ore" reads as "deepslate coal ore". */
    private String prettyName(String id) {
        int colon = id.indexOf(':');
        return (colon < 0 ? id : id.substring(colon + 1)).replace('_', ' ');
    }
}
