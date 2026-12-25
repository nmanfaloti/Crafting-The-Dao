package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.mixin.AbstractFurnaceAccessor;
import net.ctd.ctdmod.mixin.BrewingStandAccessor;
import net.ctd.ctdmod.mixin.HopperAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Moves the clock of the machines of the game forward, which is much faster than ticking them. It always stops one tick
 * before something happens, and lets the machine do it. Unknown machines are left alone.
 */
final class MachineClock {
    private MachineClock() {
    }

    /** Skips up to some ticks of a machine. Returns how many of them it still needs. */
    static int skip(BlockEntity machine, int ticks) {
        if (machine instanceof AbstractFurnaceAccessor furnace) {
            return ticks - skipCooking(furnace, ticks);
        }
        if (machine instanceof BrewingStandAccessor stand) {
            int skipped = skippable(stand.ctdmod$brewTime(), ticks);
            stand.ctdmod$setBrewTime(stand.ctdmod$brewTime() - skipped);
            return ticks - skipped;
        }
        if (machine instanceof HopperAccessor hopper) {
            if (hopper.ctdmod$cooldown() <= 0) {
                return 0; // It already looks for items at each tick of the game
            }
            int skipped = skippable(hopper.ctdmod$cooldown(), ticks);
            hopper.ctdmod$setCooldown(hopper.ctdmod$cooldown() - skipped);
            return ticks - skipped;
        }
        return ticks;
    }

    /** Only while something cooks: without progress, the furnace may have to start or to stop. */
    private static int skipCooking(AbstractFurnaceAccessor furnace, int ticks) {
        int progress = furnace.ctdmod$cookingProgress();
        if (progress <= 0) {
            return 0;
        }
        int skipped = skippable(Math.min(furnace.ctdmod$litTime(), furnace.ctdmod$cookingTotalTime() - progress),
                ticks);
        furnace.ctdmod$setCookingProgress(progress + skipped);
        furnace.ctdmod$setLitTime(furnace.ctdmod$litTime() - skipped);
        return skipped;
    }

    private static int skippable(int ticksLeft, int ticks) {
        return Math.max(0, Math.min(ticks, ticksLeft - 1));
    }
}
