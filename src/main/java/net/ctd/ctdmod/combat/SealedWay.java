package net.ctd.ctdmod.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The walls that nobody sees close a place for good: whatever makes someone vanish from here and appear there stops before them. */
public final class SealedWay {
    /** Between two places that are looked at, and how far before the wall one stays, in blocks. */
    private static final double STEP = 0.25;
    private static final double SHORT = 1;

    private SealedWay() {
    }

    /** The farthest place on the way to another that no such wall cuts off. */
    public static Vec3 before(Level level, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        for (double gone = 0; gone < far; gone += STEP) {
            if (isWall(level, from.add(way.scale(gone / far)))) {
                return from.add(way.scale(Math.max(0, gone - SHORT) / far));
            }
        }
        return isWall(level, to) ? from.add(way.scale(Math.max(0, far - SHORT) / far)) : to;
    }

    private static boolean isWall(Level level, Vec3 feet) {
        BlockPos pos = BlockPos.containing(feet.x, feet.y + STEP, feet.z);
        return level.getBlockState(pos).is(Blocks.BARRIER) || level.getBlockState(pos.above()).is(Blocks.BARRIER);
    }
}
