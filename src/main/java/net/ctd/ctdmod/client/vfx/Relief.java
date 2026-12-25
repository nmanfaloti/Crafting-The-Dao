package net.ctd.ctdmod.client.vfx;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The ground around a place, as met by something that spreads from it in every direction until a wall stops it. */
public final class Relief {
    private static final int DIRECTIONS = 64;
    /** Blocks between two soundings. */
    private static final float STEP = 0.5f;
    /** What spreads climbs this many blocks from one sounding to the next, and falls that many. */
    private static final int CLIMB = 1;
    private static final int DROP = 3;
    /** Blocks over which it dies down against a wall. */
    private static final float SPLASH = 0.8f;

    /** Height of the ground from the centre, by direction then by distance. */
    private final float[][] heights;
    /** Distance of the wall in each direction. */
    private final float[] walls = new float[DIRECTIONS];

    public Relief(Level level, Vec3 centre, float radius) {
        int soundings = Mth.ceil(radius / STEP) + 2;
        heights = new float[DIRECTIONS][soundings];
        for (int i = 0; i < DIRECTIONS; i++) {
            float angle = Mth.TWO_PI * i / DIRECTIONS;
            float[] line = heights[i];
            walls[i] = Float.MAX_VALUE;
            for (int j = 1; j < soundings; j++) {
                float ground = ground(level, centre.add(Mth.cos(angle) * j * STEP, line[j - 1], Mth.sin(angle) * j * STEP));
                if (Float.isNaN(ground) && walls[i] == Float.MAX_VALUE) {
                    walls[i] = j * STEP;
                }
                line[j] = walls[i] < Float.MAX_VALUE ? line[j - 1] : (float) (ground - centre.y);
            }
            smooth(line);
        }
    }

    /** The top of the ground near this place, or NaN when a wall stands there. */
    private static float ground(Level level, Vec3 near) {
        BlockPos start = BlockPos.containing(near.x, near.y + 0.01, near.z);
        for (int dy = CLIMB + 1; dy >= -DROP; dy--) {
            BlockPos pos = start.above(dy);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            FluidState fluid = level.getFluidState(pos);
            if (!shape.isEmpty() || !fluid.isEmpty()) {
                double top = Math.max(shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y), fluid.getHeight(level, pos));
                return pos.getY() + top > near.y + CLIMB + 0.5 ? Float.NaN : (float) (pos.getY() + top);
            }
        }
        return (float) near.y - DROP;
    }

    /** Steps of blocks become slopes. */
    private static void smooth(float[] line) {
        float before = line[0];
        for (int j = 1; j < line.length - 1; j++) {
            float here = line[j];
            line[j] = (before + 2 * here + line[j + 1]) / 4;
            before = here;
        }
    }

    /** Height of the ground above the centre. */
    public float height(float angle, float distance) {
        float at = Mth.positiveModulo(angle / Mth.TWO_PI, 1) * DIRECTIONS;
        int i = (int) at % DIRECTIONS;
        return Mth.lerp(at - (int) at, along(heights[i], distance), along(heights[(i + 1) % DIRECTIONS], distance));
    }

    private static float along(float[] line, float distance) {
        float at = Mth.clamp(distance / STEP, 0, line.length - 1.001f);
        return Mth.lerp(at - (int) at, line[(int) at], line[(int) at + 1]);
    }

    /** 1 in the open, down to 0 past the wall that stands in this direction. */
    public float open(float angle, float distance) {
        float at = Mth.positiveModulo(angle / Mth.TWO_PI, 1) * DIRECTIONS;
        int i = (int) at % DIRECTIONS;
        return Mth.lerp(at - (int) at, before(walls[i], distance), before(walls[(i + 1) % DIRECTIONS], distance));
    }

    private static float before(float wall, float distance) {
        return Mth.clamp((wall - distance) / SPLASH + 0.5f, 0, 1);
    }
}
