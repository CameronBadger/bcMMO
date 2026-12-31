package dev.badger.mcmmo.mixin;

import dev.badger.mcmmo.perk.Brewers;
import dev.badger.mcmmo.perk.Injected;
import dev.badger.mcmmo.perk.PerkValues;
import dev.badger.mcmmo.xp.Earned;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Catalysis, and the experience a finished brew pays.
 *
 * <p>A brewing stand counts down one tick per server tick and has no idea who filled it, so the
 * perk cannot be read off the block. {@link Brewers} remembers which player last opened each
 * stand, and that player's level is the one that applies. A stand nobody has touched since the
 * server started brews at the ordinary speed.
 *
 * <p>The extra speed is spent as extra ticks of the same countdown rather than by rewriting how
 * long a brew takes, so the bubbling animation, the fuel and the recipe all behave exactly as
 * they did and only the clock moves faster.
 */
@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingStandBlockEntityMixin {

    /**
     * Alchemy experience, paid the moment a brew completes.
     *
     * <p>Read at the end, when the bottles hold what was made rather than what went in, because
     * the payout depends on what came out: an effect potion, an extended or amplified one, a
     * throwable one. The stand's three bottle slots are each paid for separately, since each is a
     * potion the stand actually produced.
     *
     * <p>The same player's level that drives Catalysis is the one paid here, for the same reason:
     * a stand remembers nobody, so the last person to open it is whose brew this is.
     */
    @Inject(method = "doBrew", at = @At("TAIL"))
    private static void mcmmo$brewFinished(ServerLevel level, BlockPos pos,
                                           BrewingStandBlockEntity stand, CallbackInfo callback) {
        ServerPlayer brewer = Brewers.at(level, pos);
        if (brewer == null) {
            return;
        }
        for (int bottle = 0; bottle < 3; bottle++) {
            Earned.brewed(brewer, stand.getItem(bottle));
            // Longer Fuse writes itself onto the bottle, so it has to happen here, while the
            // bottle is still in the stand and before anybody can take it out.
            Injected.brewed(brewer, stand.getItem(bottle));
        }
    }

    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void mcmmo$catalysis(ServerLevel level, BlockPos pos, BlockState state,
                                        BrewingStandBlockEntity stand, CallbackInfo callback) {
        if (Brewers.isCatalysing()) {
            return;
        }
        ServerPlayer brewer = Brewers.at(level, pos);
        if (brewer == null) {
            return;
        }

        // Written in the data as the percentage ADDED, so 300% is mcMMO's four times as fast.
        double added = PerkValues.of(brewer, "alchemy", "catalysis");
        if (added <= 0.0) {
            return;
        }

        // One extra tick per full hundred percent, plus a share of the remainder, so the gain is
        // smooth rather than arriving in jumps as the level rises.
        int extra = (int) (added / 100.0);
        double fraction = added / 100.0 - extra;
        if (fraction > 0.0 && brewer.getRandom().nextDouble() < fraction) {
            extra++;
        }
        if (extra <= 0) {
            return;
        }
        int runs = extra;
        Brewers.whileCatalysing(() -> {
            for (int again = 0; again < runs; again++) {
                BrewingStandBlockEntity.serverTick(level, pos, state, stand);
            }
        });
    }
}
