package net.ctd.ctdmod.worldgen.land;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** Lines that run through the lands from one chunk to the next: gorges and paths. The same in all worlds, only the lands move. */
public final class LandNoise {
    private static final SimplexNoise NOISE = new SimplexNoise(new LegacyRandomSource(2417));
    private static final double GORGE = 0.09;
    private static final double PATH = 0.055;

    private LandNoise() {
    }

    private static double line(int x, int z, double scale) {
        return Math.abs(NOISE.getValue(x * scale, z * scale) + 0.22 * NOISE.getValue(x * scale * 5 + 100, z * scale * 5));
    }

    /** 1 in the middle of a gorge, 0 at its edge, less outside. */
    public static float gorge(int x, int z) {
        return (float) (1 - line(x, z, 0.0055) / GORGE);
    }

    public static boolean isPath(int x, int z) {
        return line(x + 5000, z, 0.009) < PATH;
    }

    /** From dark to light, each close to the next: no block stands out. */
    private static final Block[] ROCK = {Blocks.DEEPSLATE, Blocks.TUFF, Blocks.STONE, Blocks.ANDESITE};
    private static final int FOOT = 84;
    private static final double TALL = 34;

    /**
     * The rock of a cliff: dark at its foot and in its hollows, light on its crests and at its top, with long vertical stains.
     *
     * @param hollow how many blocks lower than around it is, less than 0 for a crest
     */
    public static BlockState cliff(BlockPos at, double hollow) {
        double tone = (at.getY() - FOOT) / TALL - Mth.clamp(0.3 * hollow, -0.9, 1.1)
                + 0.7 * NOISE.getValue(at.getX() * 0.025, at.getZ() * 0.025 + at.getY() * 0.012)
                + 0.45 * NOISE.getValue(at.getX() * 0.14, at.getZ() * 0.14 + at.getY() * 0.015)
                + 0.3 * NOISE.getValue(at.getX() * 0.6, at.getY() * 0.35 + at.getZ() * 0.6);
        return ROCK[Mth.clamp(Mth.floor(tone), 0, ROCK.length - 1)].defaultBlockState();
    }

    /** Moss holds in stains on damp rock, never block by block. */
    static boolean isMossy(BlockPos at) {
        return NOISE.getValue(at.getX() * 0.08 + 300, at.getY() * 0.1 + at.getZ() * 0.08) > 0.42;
    }

    /** From -1 to 1, slowly: where the bamboos are old and tall, and the color of their leaves. */
    public static double grove(int x, int z) {
        return Mth.clamp(NOISE.getValue(x * 0.011 - 70, z * 0.011) + 0.25 * NOISE.getValue(x * 0.05, z * 0.05 + 40), -1, 1);
    }

    static double wave(int x, int z) {
        return NOISE.getValue(x * 0.02, z * 0.02);
    }
}
