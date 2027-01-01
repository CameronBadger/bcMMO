package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.player.PlayerSkills;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Alchemy's Longer Fuse: a brewed potion lasts longer than the game allows.
 *
 * <p>This absorbed the five Concoctions milestones. Their idea was brewing ingredients the game
 * does not accept, which would have meant rewriting what a brewing stand will take; this reaches
 * the same place - potions a vanilla brewer cannot make - by the route the crafting perks already
 * use, and one mechanic with five steps beats five names for one mechanic.
 *
 * <p>The game turns out to have the exact component for it. A potion carries a duration scale, and
 * every effect read out of that potion is multiplied by it, so the whole perk is one number on one
 * bottle. Nothing about the brewing is touched and nothing about drinking is touched.
 *
 * <p>It is written onto the bottle rather than onto the drinker, which matters: a potion brewed by
 * a master is still a long potion when somebody else drinks it, and that makes brewing worth doing
 * for other people.
 */
public final class PotionPerks {

    private final SkillRegistry registry;

    public PotionPerks(SkillRegistry registry) {
        this.registry = registry;
    }

    /** One bottle a brewing stand has just finished, with the brewer it belongs to. */
    public void brewed(ServerPlayer brewer, ItemStack bottle) {
        if (bottle.isEmpty() || !Perks.earns(brewer)) {
            return;
        }
        String item = BuiltInRegistries.ITEM.getKey(bottle.getItem()).getPath();
        if (!item.equals("potion") && !item.equals("splash_potion")
                && !item.equals("lingering_potion")) {
            return;
        }
        if (!bottle.has(DataComponents.POTION_CONTENTS)) {
            return;
        }

        SkillDefinition alchemy = registry.get("alchemy").orElse(null);
        if (alchemy == null) {
            return;
        }
        Perk perk = alchemy.perk("longer_fuse").orElse(null);
        if (perk == null || perk.isLocked(PlayerSkills.level(brewer, alchemy))) {
            return;
        }
        double percent = Perks.value(brewer, alchemy, "longer_fuse");
        if (percent <= 0.0) {
            return;
        }

        // Multiplied rather than added to whatever is already there, so brewing a long potion
        // again does not stack the perk onto itself.
        float already = bottle.getOrDefault(DataComponents.POTION_DURATION_SCALE, 1.0f);
        float scale = (float) (1.0 + percent / 100.0);
        if (already >= scale) {
            return;
        }

        bottle.set(DataComponents.POTION_DURATION_SCALE, scale);
        PerkLog.note(brewer, "Longer Fuse stretched it to " + Math.round(scale * 100.0f) + "%");
        Feedback.brewStretched(brewer);
    }
}
