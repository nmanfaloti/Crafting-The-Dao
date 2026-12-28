package net.ctd.ctdmod.worldgen.land;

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

    static double wave(int x, int z) {
        return NOISE.getValue(x * 0.02, z * 0.02);
    }
}
