package net.ctd.ctdmod.client.skill.art.paint;

import net.ctd.ctdmod.client.vfx.InkBrush;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/** Strokes of ink that several arts of Wudang share. */
final class InkTouches {
    static final float BLACK = InkBrush.BLACK;
    static final float WHITE = InkBrush.WHITE;
    /** Turn from one to the next that never lines them up, in radians. */
    private static final float GOLDEN = 2.39996f;
    private static final int POINTS = 20;
    private static final int SWEPT = 10;

    private InkTouches() {
    }

    /** A stroke that lies on a circle, its head first. @param from the angle of its head @param length of its arc, in radians, behind it @param wave how much it goes up and down */
    static void ribbon(InkBrush ink, Vec3 middle, float far, float from, float length, float wave, float tone, float half, float shown, int seed) {
        if (shown < 0.01f) {
            return;
        }
        Vec3[] points = new Vec3[POINTS];
        for (int i = 0; i < POINTS; i++) {
            float angle = from + length * (1 - (float) i / (POINTS - 1));
            points[i] = middle.add(Mth.cos(angle) * far, wave * Mth.sin(angle * 2 + seed), Mth.sin(angle) * far);
        }
        ink.stroke(points, on -> half * (0.3f + 0.7f * on), tone, 0.05f, shown, seed);
    }

    /**
     * Claws of a wave all over a circle, only where one is allowed: all bend the way of the current.
     *
     * @param gone 0 to 1, their whole life; nothing outside of it
     */
    static void claws(InkBrush ink, Vec3 middle, float size, int count, float high, float tone, float gone, int seed, Predicate<Vec3> where) {
        if (gone <= 0 || gone >= 1) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float angle = (i + seed) * GOLDEN;
            float far = size * Mth.sqrt((i + 0.5f) / count);
            Vec3 at = middle.add(Mth.cos(angle) * far, 0, Mth.sin(angle) * far);
            if (where.test(at)) {
                float chance = Mth.frac((i + seed) * 0.618f);
                float tall = high * (0.5f + 0.7f * chance);
                float aside = angle - Mth.HALF_PI + 0.7f * (Mth.frac(chance * 7.3f) - 0.5f);
                ink.curl(at, new Vec3(Mth.cos(aside), 0, Mth.sin(aside)), tall, tall * (0.8f + 0.5f * chance), 0.14f + 0.13f * tall, tone, gone * (0.82f + 0.18f * chance), 1, i + seed);
            }
        }
    }

    /**
     * One stroke of a great brush laid over the ground, flat.
     *
     * @param drawn how much of it is there, 0 to 1 @param gone how dry it is, 0 to 1 @param arch how high its middle is, in blocks
     */
    static void swept(InkBrush ink, Vec3 from, Vec3 to, float half, float arch, float tone, float drawn, float gone, int seed) {
        if (drawn <= 0 || gone >= 1) {
            return;
        }
        Vec3 way = to.subtract(from);
        Vec3 side = new Vec3(-way.z, 0, way.x).normalize().scale(half);
        Vec3[] left = new Vec3[SWEPT];
        Vec3[] right = new Vec3[SWEPT];
        for (int i = 0; i < SWEPT; i++) {
            float on = drawn * i / (SWEPT - 1);
            Vec3 at = from.add(way.scale(on)).add(0, 0.12 + arch * Mth.sin(Mth.PI * on), 0);
            left[i] = at.subtract(side);
            right[i] = at.add(side).add(0, 0.5 * half, 0);
        }
        ink.sheet(left, right, tone, gone, 1 - gone * gone, seed);
    }

    /** Jets all over a circle, only where one is allowed. @param gone 0 to 1, their whole life; nothing outside of it */
    static void fountains(InkBrush ink, Vec3 middle, float size, int count, float high, float tone, float gone, int seed, Predicate<Vec3> where) {
        if (gone <= 0 || gone >= 1) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float angle = (i + seed) * GOLDEN;
            float far = size * Mth.sqrt((i + 0.5f) / count);
            Vec3 at = middle.add(Mth.cos(angle) * far, 0, Mth.sin(angle) * far);
            if (where.test(at)) {
                float chance = Mth.frac((i + seed) * 0.618f);
                ink.jet(at, 0.55f + 0.45f * chance, high * (0.45f + 0.65f * chance), tone, gone * (0.82f + 0.18f * chance) + 0.001f, 1, i + seed);
            }
        }
    }
}
