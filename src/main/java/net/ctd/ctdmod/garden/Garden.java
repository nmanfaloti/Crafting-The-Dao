package net.ctd.ctdmod.garden;

import net.ctd.ctdmod.forge.ForgeElement;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** What its ground and its neighbours change for an herb. */
public final class Garden {
    private Garden() {
    }

    /** How much faster or slower it grows there. */
    public static float speed(Level level, BlockPos herb, ForgeElement element) {
        return GardenSettings.SOIL_SPEED[SpiritSoilBlock.qi(level, herb.below())] * Neighbours.of(level, herb, element).speed();
    }

    /** It grew by a century. */
    public static void grown(Level level, BlockPos herb, RandomSource random) {
        if (random.nextFloat() < GardenSettings.DRAIN) {
            SpiritSoilBlock.drink(level, herb.below());
        }
    }
}
