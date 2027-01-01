package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Whether a block is one of the blocks a perk names.
 *
 * <p>The lists in the skill files mix tag names with plain block ids, because some sets of blocks
 * already have a name the game knows and some do not. Both are understood here: anything starting
 * with a hash is asked of the block's own tags, and everything else is compared by registry name.
 *
 * <p>Exclusions win. A perk that lists a wide tag and then excludes a narrower one reads the way
 * a person would expect it to, which is how the mining perks are written.
 */
public final class BlockMatch {
    private BlockMatch() {
    }

    /** True when the perk's applies-to list covers this block and its excludes list does not. */
    public static boolean matches(Perk perk, BlockState state) {
        if (listHas(perk.excludes, state)) {
            return false;
        }
        return listHas(perk.appliesTo, state);
    }

    /** True when one list of tag names and block ids covers this block. */
    public static boolean listHas(List<String> entries, BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        for (String entry : entries) {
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
