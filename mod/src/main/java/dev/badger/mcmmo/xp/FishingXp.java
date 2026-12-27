package dev.badger.mcmmo.xp;

import dev.badger.mcmmo.data.SkillDefinition;
import dev.badger.mcmmo.data.SkillRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Fishing earns on the catch, and what the catch is worth depends on what it was.
 *
 * <p>The game sorts its fishing loot into fish, treasure and junk inside a loot table, and a mod
 * is handed the result rather than the category. Rather than guess from the item, the skill's own
 * data names which items are treasure and which are junk; anything it does not name is a fish,
 * which is both the common case and the safe default for a datapack that adds catches of its own.
 */
public final class FishingXp {

    private final SkillRegistry registry;
    private final ActionXp actions;

    public FishingXp(SkillRegistry registry, ActionXp actions) {
        this.registry = registry;
        this.actions = actions;
    }

    /** One stack reeled in. */
    public void caught(ServerPlayer angler, ItemStack catchStack) {
        if (catchStack.isEmpty()) {
            return;
        }
        SkillDefinition fishing = registry.get("fishing").orElse(null);
        if (fishing == null) {
            return;
        }

        String item = BuiltInRegistries.ITEM.getKey(catchStack.getItem()).toString();
        String action = fishing.xp.actionCategories.getOrDefault(item, "fish_caught");
        actions.pay(angler, "fishing", action, 1.0);
    }
}
