package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;
import java.util.function.Function;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The daggers of the Tang, one of a pair: black lacquer, old bronze and green, a groove for the poison, and a snake around the handle of the master. */
final class TangDagger extends SectWeapon {
    private static final int COAL = dyed(METAL, 0x63616A), BRONZE = dyed(METAL, 0xB4904E), DARK_BRONZE = dyed(METAL, 0x6E5730), GREEN = dyed(PAINT, 0x1F5A40), BLACK = dyed(PAINT, 0x201F24), VENOM = dyed(PAINT, 0x2E9A58), VIOLET = dyed(GEM, 0x9A3CD0), LIVING_VIOLET = dyed(SPIRIT_GEM, 0x9A3CD0);
    private static final float LOW = 0.015f, GUARD = -0.010f, HANDLE_LOW = -0.226f, HANDLE = 0.0218f, RING_AT = -0.286f;

    private TangDagger(Map<Integer, Integer> instead) {
        super(instead);
    }

    /** Dark steel, wrapped in black. */
    static TangDagger disciple() {
        TangDagger dagger = new TangDagger(Map.of(STEEL, dyed(METAL, 0x8C8E96), HAIR, dyed(TRESS, 0x24563E)));
        dagger.leaf(0.55f, 0.040f, 0);
        dagger.groove(BLACK, 0.40f);
        Plate guard = dagger.guard(0.0215f, 0.90f, COAL, COAL);
        dagger.raised(guard, COAL, 0.0026f, line(14, v(0.012, GUARD - 0.008, 0), v(0.034, GUARD + 0.002, 0), v(0.056, GUARD + 0.018, 0)));
        dagger.handle(COAL, COAL);
        dagger.wound(dyed(SILK, 0x2C2A30), HANDLE_LOW, -0.050f, 16, SIDES, FLAT, 0.0026f, k -> HANDLE);
        dagger.hangingRing(COAL, RING_AT, 0.0310f, 0.0078f);
        return dagger;
    }

    /** Green enamel in bronze, an amethyst. */
    static TangDagger expert() {
        TangDagger dagger = new TangDagger(Map.of(STEEL, dyed(METAL, 0x787A84), HAIR, dyed(TRESS, 0x2C7452)));
        dagger.leaf(0.57f, 0.042f, 0);
        dagger.groove(VENOM, 0.42f);
        Plate guard = dagger.guard(0.0230f, 1, GREEN, BRONZE);
        dagger.raised(guard, BRONZE, 0.0028f, volute(0.050f, GUARD + 0.016f, 0.0085f, 3.4f, 1.3f, 0.018f, GUARD - 0.012f, 0.032f, GUARD - 0.002f));
        dagger.jewel(VIOLET, BRONZE, 0, GUARD, 0.0230f, 0.0095f, 0.0120f);
        dagger.handle(DARK_BRONZE, BRONZE);
        dagger.wound(dyed(SILK, 0x1E4A38), HANDLE_LOW, -0.050f, 16, SIDES, FLAT, 0.0026f, k -> HANDLE);
        dagger.hangingRing(BRONZE, RING_AT, 0.0330f, 0.0084f);
        dagger.tassel(v(0, RING_AT - 0.037, 0), v(0.010, RING_AT - 0.084, 0.004), 0.085f, 26);
        return dagger;
    }

    /** Its blade waves as the snake that holds its handle. */
    static TangDagger master() {
        TangDagger dagger = new TangDagger(Map.of(STEEL, dyed(METAL, 0x55585F), EDGE, dyed(METAL, 0xB8D2C0), HAIR, dyed(TRESS, 0x6B3A86)));
        dagger.leaf(0.60f, 0.045f, 0.0085f);
        dagger.groove(dyed(SPIRIT_GEM, 0x2FC46C), 0.45f);
        Plate guard = dagger.guard(0.0250f, 1.20f, GREEN, BRONZE);
        dagger.raised(guard, BRONZE, 0.0032f, volute(0.062f, GUARD + 0.020f, 0.0105f, 3.4f, 1.4f, 0.024f, GUARD - 0.014f, 0.040f, GUARD - 0.002f));
        dagger.jewel(LIVING_VIOLET, BRONZE, 0, GUARD, 0.0250f, 0.0125f, 0.0160f);
        dagger.handle(DARK_BRONZE, BRONZE);
        dagger.grip(BLACK, HANDLE_LOW, -0.050f, HANDLE);
        dagger.snake();
        dagger.hangingRing(BRONZE, RING_AT, 0.0350f, 0.0092f);
        dagger.bead(LIVING_VIOLET, v(0, RING_AT, 0), 0.0280f, 0.0280f, 0.0085f);
        dagger.tassel(v(0, RING_AT - 0.040, 0), v(0.010, RING_AT - 0.090, 0.004), 0.105f, 30);
        return dagger;
    }

    /** Eight legs of black steel spread around an amethyst: the spider that holds the blade. */
    static TangDagger leader() {
        TangDagger dagger = new TangDagger(Map.of(STEEL, dyed(METAL, 0x3E3D48), EDGE, dyed(METAL, 0xC9C2DC), HAIR, dyed(TRESS, 0x5A2A7C)));
        dagger.leaf(0.66f, 0.050f, 0);
        dagger.groove(dyed(SPIRIT_GEM, 0x2FC46C), 0.50f);
        dagger.web();
        dagger.legs();
        dagger.plate(Plate.mirrored(GUARD, 0.0270f, 0, 0.046f, 0.024f, 0.036f, 0.036f, 0.010f, 0.030f, -0.016f, 0.014f, -0.030f, 0, -0.034f), BLACK, BRONZE, 0.0042f);
        dagger.jewel(LIVING_VIOLET, BRONZE, 0, GUARD + 0.004f, 0.0270f, 0.0165f, 0.0240f);
        dagger.handle(DARK_BRONZE, BRONZE);
        dagger.laces(BLACK, dyed(SILK, 0x54307A), HANDLE_LOW, -0.052f);
        dagger.hangingRing(BRONZE, RING_AT, 0.0370f, 0.0098f);
        dagger.bead(LIVING_VIOLET, v(0, RING_AT, 0), 0.0295f, 0.0295f, 0.0090f);
        dagger.tassel(v(0, RING_AT - 0.042, 0), v(0.010, RING_AT - 0.092, 0.004), 0.125f, 34);
        return dagger;
    }

    /** Threads etched on the blade, from the groove to the edges. */
    private void web() {
        for (int i = 0; i < 5; i++) {
            float y = 0.120f + 0.075f * i;
            float size = 1 - 0.11f * i;
            chased(VIOLET, 0.0011f, 0.0003f, line(12, v(0.004, y + 0.030, 0), v(0.014 * size, y + 0.014, 0), v(0.028 * size, y + 0.012, 0)));
            chased(VIOLET, 0.0009f, 0.0003f, line(8, v(0.003, y, 0), v(0.026 * size, y + 0.040, 0)));
        }
    }

    /** Four on each side: they rise, bend, and end in points, two to the blade and two to the hand. */
    private void legs() {
        float[][] knees = {{0.066f, 0.076f, 0.082f, 0.168f}, {0.094f, 0.046f, 0.130f, 0.108f}, {0.092f, 0.000f, 0.134f, -0.052f}, {0.062f, -0.030f, 0.088f, -0.110f}};
        for (int side = -1; side <= 1; side += 2) {
            for (float[] knee : knees) {
                Vector3f from = v(side * 0.022, GUARD + 0.25 * knee[1], 0);
                Vector3f bend = v(side * knee[0], GUARD + knee[1], 0);
                Vector3f[] leg = broken(from, bend, v(side * knee[2], GUARD + knee[3], 0));
                round(COAL, leg, at -> v(0, 0, 1), k -> 0.0088f * (1 - 0.88f * k), k -> 0.0105f * (1 - 0.85f * k), 6);
                bead(BRONZE, bend, 0.0085f, 0.0085f, 0.0105f);
            }
        }
    }

    /** Narrow at its waist; {@code wave} makes its edges turn from side to side. */
    private void leaf(float tip, float wide, float wave) {
        Function<Float, Float> plain = k -> {
            if (k < 0.30f) {
                return Mth.lerp(smooth(k / 0.30f), wide, 0.74f * wide);
            }
            if (k < 0.62f) {
                return Mth.lerp(smooth((k - 0.30f) / 0.32f), 0.74f * wide, 0.94f * wide);
            }
            return 0.94f * wide * (1 - (float) Math.pow((k - 0.62f) / 0.38f, 1.7));
        };
        blade(LOW, tip, 0.0140f, k -> plain.apply(k) + wave * Mth.sin(k * 20) * Mth.clamp(4 * k, 0, 1) * Mth.clamp(3.2f * (1 - k), 0, 1) * plain.apply(k) / wide);
    }

    /** Where the poison is kept. */
    private void groove(int matter, float high) {
        drawn(matter, k -> 0.0040f * (1 - 0.75f * k), 0.0004f, v(0, 0.060, 0), v(0, 0.5 * high, 0), v(0, high, 0));
    }

    private Plate guard(float thick, float size, int hollow, int band) {
        Plate guard = Plate.mirrored(GUARD, thick, 0, 0.026f * size, 0.030f * size, 0.022f * size, 0.052f * size, 0.036f * size, 0.080f * size, 0.050f * size, 0.078f * size, 0.020f * size, 0.056f * size, -0.006f * size, 0.028f * size, -0.018f * size, 0, -0.030f * size);
        plate(guard, hollow, band, 0.0038f);
        return guard;
    }

    private void handle(int hollow, int band) {
        ferrule(hollow, band, -0.056f, -0.036f, 0.0262f);
        ferrule(hollow, band, -0.246f, -0.224f, 0.0262f);
        turned(band, SIDES, FLAT, -0.244f, 0.0230f, -0.252f, 0.0150f, -0.258f, 0.0100f);
    }

    /** Of bronze, coiled around the lacquer, its head under the guard. */
    private void snake() {
        Vector3f[] body = ligne(90, k -> {
            float angle = 0.5f + Mth.TWO_PI * 2.6f * k;
            float far = HANDLE + 0.0048f;
            return v(far * Mth.cos(angle), Mth.lerp(k, HANDLE_LOW + 0.012f, -0.070f), (FLAT * HANDLE + 0.0048f) * Mth.sin(angle));
        });
        Function<Float, Float> size = k -> 0.0062f * Mth.sqrt(Mth.clamp(4 * k, 0, 1)) * (k > 0.90f ? 1 + 0.45f * Mth.sin(Mth.PI * (k - 0.90f) / 0.10f) : 1) * Mth.sqrt(Mth.clamp((1.002f - k) * 40, 0, 1));
        round(BRONZE, body, at -> v(at.x, 0, at.z), size, k -> 0.80f * size.apply(k), 12);
    }
}
