package dev.badger.bcmmo.perk;

import dev.badger.bcmmo.data.Perk;
import dev.badger.bcmmo.data.SkillDefinition;
import dev.badger.bcmmo.data.SkillRegistry;
import dev.badger.bcmmo.feedback.Feedback;
import dev.badger.bcmmo.player.PlayerSkills;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * Fishing's Shake: hook a mob and whatever it is holding comes loose.
 *
 * <p>Axes already take a weapon out of a mob's hand, and the mod's own rule is that a perk which
 * repeats something the game or another skill already does is not worth having. This is kept
 * because it is deliberately the other way of doing it rather than a better one. Axes is a chance,
 * in melee, on the main hand alone, and the mob is being hit at the time. This is certain, at the
 * length of a cast, reaches the off hand as well, and the mob is never touched. A player who wants
 * a piglin's gold ingot without standing next to the piglin has a way to get it, and a player
 * already swinging an axe loses nothing.
 *
 * <p>The cost is charged by the game rather than here: hooking a mob takes five points off the rod
 * where a fish takes one, which is four casts' worth of wear for every shake. Nothing extra is
 * added on top, because a perk that charges twice for one action reads as a bug.
 *
 * <p>Which slots it reaches is the data's decision, not this class's. Held items only is what the
 * perk announces and what the file lists; adding the armour slots to that list would extend it with
 * no change here at all.
 */
public final class Shake {

    private final SkillRegistry registry;

    public Shake(SkillRegistry registry) {
        this.registry = registry;
    }

    /**
     * Called as a rod with something hooked on it is reeled in, before the mob is pulled.
     *
     * <p>Never players. A rod that could strip another player's off hand at twenty blocks is a
     * different perk altogether, and not one anybody asked for.
     */
    public void hooked(ServerPlayer angler, Entity hooked) {
        if (!(hooked instanceof Mob mob) || hooked instanceof ServerPlayer) {
            return;
        }
        if (!Perks.earns(angler)) {
            return;
        }

        SkillDefinition fishing = registry.get("fishing").orElse(null);
        if (fishing == null) {
            return;
        }
        Perk perk = fishing.perk("shake").orElse(null);
        if (perk == null || perk.isLocked(PlayerSkills.level(angler, fishing))) {
            return;
        }
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }

        // The first listed slot that is holding anything, so one cast takes one piece and no more.
        for (String slotName : perk.appliesTo) {
            EquipmentSlot slot = slotFor(slotName);
            if (slot == null) {
                continue;
            }
            ItemStack held = mob.getItemBySlot(slot);
            if (held.isEmpty()) {
                continue;
            }

            double chance = Perks.value(angler, fishing, "shake");
            if (Perks.times(chance, false, angler.getRandom()) <= 0) {
                PerkLog.note(angler, "Shake " + PerkLog.chance(chance) + " no");
                return;
            }

            ItemStack taken = held.copy();
            mob.setItemSlot(slot, ItemStack.EMPTY);
            mob.spawnAtLocation(level, taken);
            PerkLog.note(angler, "Shake took " + slotName + ": " + taken.getCount() + "x "
                    + taken.getHoverName().getString());
            Feedback.shaken(angler, mob);
            return;
        }

        PerkLog.note(angler, "Shake: it was holding nothing");
    }

    /**
     * The slot the data names, or null when it names nothing the game has.
     *
     * <p>Matched against the game's own names rather than converted, so a typo in the file turns
     * into a slot that is quietly skipped instead of a crash on the first cast.
     */
    private static EquipmentSlot slotFor(String named) {
        String wanted = named.toLowerCase(Locale.ROOT);
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot.getName().equals(wanted)) {
                return slot;
            }
        }
        return null;
    }
}
