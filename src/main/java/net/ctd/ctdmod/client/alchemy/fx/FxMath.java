package net.ctd.ctdmod.client.alchemy.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Small curves shared by the alchemy effects. */
final class FxMath {
    private FxMath() {
    }

    /** Always the same number between 0 and 1 for the same two seeds. */
    static float random(int a, int b) {
        long h = a * 73856093L ^ b * 19349663L;
        h = (h ^ h >>> 13) * 1274126177L;
        return ((h ^ h >>> 16) & 0xFFFFFF) / (float) 0x1000000;
    }

    static float smooth(float t) {
        float c = Mth.clamp(t, 0, 1);
        return c * c * (3 - 2 * c);
    }

    /** 0 before {@code from}, 1 after {@code to}. */
    static float ramp(float t, float from, float to) {
        return smooth((t - from) / (to - from));
    }

    /** Rises from {@code in} to {@code full}, falls from {@code fall} to {@code out}. */
    static float window(float t, float in, float full, float fall, float out) {
        return Math.min(ramp(t, in, full), 1 - ramp(t, fall, out));
    }

    /** 1 at {@code at}, dying out over {@code length} ticks; 0 before. */
    static float hit(float t, float at, float length) {
        float x = (t - at) / length;
        return x < 0 || x > 1 ? 0 : (1 - x) * (1 - x);
    }

    static int mix(float t, int from, int to) {
        float c = Mth.clamp(t, 0, 1);
        return Math.round(Mth.lerp(c, from >> 16 & 0xFF, to >> 16 & 0xFF)) << 16
                | Math.round(Mth.lerp(c, from >> 8 & 0xFF, to >> 8 & 0xFF)) << 8 | Math.round(Mth.lerp(c, from & 0xFF, to & 0xFF));
    }

    /** {@code count} points of a path between two progresses. */
    static List<Vec3> path(DoubleFunction<Vec3> path, double from, double to, int count) {
        List<Vec3> points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            points.add(path.apply(Mth.lerp((double) i / (count - 1), from, to)));
        }
        return points;
    }
}
