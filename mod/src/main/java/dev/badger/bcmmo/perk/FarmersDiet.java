package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Herbalism, Farmer's Diet: food goes further.
 *
 * <p>mcMMO's five ranks, unchanged: one extra hunger point at level 1, rising to five by level 800.
 *
 * <p>The game offers no event for finishing a meal, so this watches for the last tick of one. A
 * player eating holds the food with a countdown attached, and the tick before that countdown
 * reaches zero is the moment the meal is certain to land: early enough that the extra arrives as
 * part of the same mouthful, late enough that a cancelled meal pays nothing.
 */
public final class FarmersDiet {
    private final SkillRegistry registry;

    public FarmersDiet(SkillRegistry registry) {
        this.registry = registry;
    }

    public void tick(MinecraftServer server) {
        SkillDefinition herbalism = registry.get("herbalism").orElse(null);
        if (herbalism == null) {
            return;
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!Perks.earns(player) || !player.isUsingItem()) {
                continue;
            }
            if (player.getUseItemRemainingTicks() != 1) {
                continue;
            }

            ItemStack meal = player.getUseItem();
            if (!meal.has(DataComponents.FOOD)) {
                continue;
            }

            int extra = (int) Math.round(Perks.value(player, herbalism, "farmers_diet"));
            if (extra <= 0) {
                continue;
            }

            player.getFoodData().eat(extra, 0.0f);
            PerkLog.note(player, "Farmer's Diet gave " + extra + " more hunger");
            Feedback.wellFed(player);
        }
    }
}
