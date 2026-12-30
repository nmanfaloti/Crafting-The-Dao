package net.ctd.ctdmod.client.land;

import net.ctd.ctdmod.core.definition.CTDLands;
import net.ctd.ctdmod.worldgen.land.LandNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** A sea is not of one green: old groves are deep and blue, young ones golden, and each goes slowly into the next. */
public final class BambooColors {
    private static final int OLD = 0xFF9CDCC8;
    private static final int YOUNG = 0xFFFFF496;
    private static final int PLAIN = 0xFFE0F0D0;

    private BambooColors() {
    }

    public static void register(RegisterColorHandlersEvent.Block event) {
        event.register(BambooColors::of, CTDLands.BAMBOO_CANOPY.block(), CTDLands.GIANT_BAMBOO.block());
    }

    private static int of(BlockState state, BlockAndTintGetter level, BlockPos at, int layer) {
        return at == null ? PLAIN : FastColor.ARGB32.lerp(Mth.clamp((float) (0.5 - LandNoise.grove(at.getX(), at.getZ())), 0, 1), OLD, YOUNG);
    }
}
