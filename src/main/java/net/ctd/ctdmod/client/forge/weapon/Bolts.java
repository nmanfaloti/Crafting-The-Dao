package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Vector3f;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Violet lightning: lines that break, again and again. */
final class Bolts {
    private static final int VIOLET = 0x6A10FF;
    private static final int PALE = 0xE2D4FF;
    private static final int DARK = 0x201030;
    /** Widths of the glow, of the line and of its heart, as shares of what is asked. */
    private static final float GLOW = 2.4f;
    private static final float HEART = 0.28f;
    /** A line is cut in two this many times. */
    private static final int BREAKS = 4;
    /** Each time, the breaks are this much smaller. */
    private static final float SMALLER = 0.55f;
    /** Ticks a line keeps its shape. */
    private static final float FLICKER = 2;
    /** Room between the lines of one body or place, when they are numbered. */
    private static final int MANY = 64;

    private Bolts() {
    }

    /** The number of the shape that lightning has at this time. */
    static int shape(int seed, float time) {
        return (seed * 31 + (int) (time / FLICKER)) * MANY;
    }

    static Vector3f any(RandomSource random) {
        return new Vector3f(random.nextFloat() * 2 - 1, random.nextFloat() * 2 - 1, random.nextFloat() * 2 - 1);
    }

    /** @param rough how far it goes aside, as a share of its length */
    static Vector3f[] line(Vector3f from, Vector3f to, float rough, int seed) {
        int last = 1 << BREAKS;
        Vector3f[] line = new Vector3f[last + 1];
        line[0] = from;
        line[last] = to;
        RandomSource random = RandomSource.create(seed);
        float aside = rough * from.distance(to);
        for (int gap = last; gap > 1; gap /= 2, aside *= SMALLER) {
            for (int i = gap / 2; i < last; i += gap) {
                line[i] = new Vector3f(line[i - gap / 2]).lerp(line[i + gap / 2], 0.5f).fma(aside, any(random));
            }
        }
        return line;
    }

    /** @param wide of its glow, in blocks: the line itself is much thinner. Both ends are thin. */
    static void draw(LightBrush light, Vector3f[] line, float wide, float strength) {
        draw(light, line, wide, VIOLET, PALE, strength);
    }

    /** The same in other colours: its light, and its heart. */
    static void draw(LightBrush light, Vector3f[] line, float wide, int rgb, int heart, float strength) {
        if (strength > 0) {
            light.ribbon(LightBrush.Light.CUT, line, k -> wide * GLOW, rgb, k -> 0.6f * strength, true, 3);
            light.ribbon(LightBrush.Light.CUT, line, k -> wide, rgb, k -> strength, true, 1);
            light.ribbon(LightBrush.Light.CUT, line, k -> wide * HEART, heart, k -> strength, true, 2);
        }
    }

    /** Lines that run on a body for a moment. @param feet where it stands */
    static void threads(LightBrush light, Vector3f feet, float half, float tall, int count, float strength, int seed) {
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < count; i++) {
            float turn = Mth.TWO_PI * random.nextFloat();
            float end = turn + 1.2f * (random.nextFloat() - 0.5f);
            float low = tall * random.nextFloat();
            float high = Mth.clamp(low + tall * (0.2f + 0.3f * random.nextFloat()) * (random.nextBoolean() ? 1 : -1), 0, tall);
            float out = half * 1.35f;
            draw(light, line(new Vector3f(feet).add(out * Mth.cos(turn), low, out * Mth.sin(turn)), new Vector3f(feet).add(out * Mth.cos(end), high, out * Mth.sin(end)),
                    0.2f, seed + i), 0.09f, strength);
        }
    }

    /** Thin black lines around where a foot fell. @param glow how much they still shine @param left how much of them is still there */
    static void burnt(LightBrush light, Vector3f foot, float size, float glow, float left, int seed) {
        RandomSource random = RandomSource.create(seed);
        int count = 9;
        for (int i = 0; i < count; i++) {
            float turn = Mth.TWO_PI * (i + 0.6f * random.nextFloat()) / count;
            float far = size * (0.45f + 0.55f * random.nextFloat());
            Vector3f[] line = line(new Vector3f(foot), new Vector3f(foot).add(far * Mth.cos(turn), 0, far * Mth.sin(turn)), 0.14f, seed + i);
            for (Vector3f point : line) {
                point.y = foot.y;
            }
            light.ribbon(LightBrush.Light.NIGHT, line, k -> 0.028f * (1.05f - k), DARK, k -> 0.9f * left, true, i);
            draw(light, line, 0.07f, glow);
        }
    }
}
