package net.ctd.ctdmod.worldgen.land;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/** The true ground, whatever already stands on it: what is tall must not be set on top of something else, up in the air. */
final class Footing {
    private static final int GORGE = 40;
    private static final int UNEVEN = 2;

    private Footing() {
    }

    /** The first free place above the ground: the terrain as it was made, less what a gorge took from it. */
    static BlockPos ground(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
        for (int i = 0; i < GORGE && !level.getBlockState(at.below()).isSolid(); i++) {
            at.move(0, -1, 0);
        }
        return at.immutable();
    }

    /** Whether this place is on top of something that stands there. */
    static boolean isPerched(WorldGenLevel level, BlockPos at) {
        return at.getY() > ground(level, at.getX(), at.getZ()).getY() + UNEVEN;
    }
}
