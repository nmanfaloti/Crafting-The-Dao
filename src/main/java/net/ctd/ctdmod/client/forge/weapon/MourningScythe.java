package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;
import java.util.function.Function;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The scythe of the elders of the Mourning Crescent: a huge black crescent with fangs on its back and a vein of ruby in its steel, held by a carved crest. */
final class MourningScythe extends SectWeapon {
    private static final int NIGHT = dyed(METAL, 0x504C5A), GOLD = dyed(METAL, 0xB8924C), RUBY = dyed(SPIRIT_GEM, 0xD01020), EBONY = dyed(TIMBER, 0x2E262C), ETCHED = dyed(METAL, 0x8A8494);
    private static final float BUTT = -1.12f, TOP = 1.12f, THICK = 0.0300f, THIN = 0.0270f, CREST = 0.930f, HAIR_TIE = 0.735f;
    private static final int ROUND = 18, ROWS = 96;

    /** The section of the crescent, from its back to its edge. */
    private static final float RIDGE = 0.0210f, RIDGE_AT = 0.20f, SHARP_AT = 0.70f, HOLLOW = 0.74f;
    private static final Vector3f[] BACK = line(ROWS, v(0, 1.060, 0), v(0.150, 1.135, 0), v(0.350, 1.150, 0), v(0.575, 1.085, 0), v(0.800, 0.935, 0), v(0.990, 0.715, 0), v(1.125, 0.440, 0), v(1.195, 0.140, 0), v(1.205, -0.060, 0));
    private static final Vector3f[] EDGE_LINE = line(ROWS, v(0.030, 0.760, 0), v(0.150, 0.790, 0), v(0.310, 0.845, 0), v(0.490, 0.820, 0), v(0.675, 0.715, 0), v(0.845, 0.555, 0), v(0.995, 0.350, 0), v(1.115, 0.125, 0), v(1.205, -0.060, 0));
    /** Behind the shaft, what balances it and hooks. */
    private static final Vector3f[] SPUR_BACK = line(40, v(0, 1.040, 0), v(-0.105, 1.085, 0), v(-0.215, 1.050, 0), v(-0.305, 0.945, 0), v(-0.345, 0.790, 0));
    private static final Vector3f[] SPUR_EDGE = line(40, v(-0.010, 0.840, 0), v(-0.085, 0.885, 0), v(-0.175, 0.905, 0), v(-0.265, 0.870, 0), v(-0.345, 0.790, 0));

    MourningScythe() {
        super(Map.of(STEEL, dyed(METAL, 0x46434E), EDGE, dyed(METAL, 0xCDD0DC), HAIR, dyed(TRESS, 0x74101E), CORD, GOLD));
        longueur = 1.38f;
        largeur = 1.55f;
        singleEdged(BACK, EDGE_LINE, RIDGE, RIDGE_AT, k -> SHARP_AT, HOLLOW);
        singleEdged(SPUR_BACK, SPUR_EDGE, 0.0190f, RIDGE_AT, k -> SHARP_AT, HOLLOW);
        fangs();
        engraving();
        shaft();
        point();
        crest();
        horsehair(HAIR_TIE, THIN, 0.24f, 96);
    }

    /** The fire goes all along the crescent. */
    @Override
    FlameSheath.Silhouette silhouette(float low, int rows) {
        return FlameSheath.Silhouette.curved(BACK, EDGE_LINE, RIDGE, rows);
    }

    // ------------------------------------------------------------------ the crescent

    /** A place on a face of the crescent: {@code k} along it, {@code across} from its back to its edge. */
    private static Vector3f on(float k, float across, float above, int front) {
        float at = Mth.clamp(k, 0, 1) * ROWS;
        int row = Math.min(ROWS - 1, (int) at);
        Vector3f back = new Vector3f(BACK[row]).lerp(BACK[row + 1], at - row);
        Vector3f edge = new Vector3f(EDGE_LINE[row]).lerp(EDGE_LINE[row + 1], at - row);
        float thinner = Math.min(1, back.distance(edge) / (0.6f * BACK[0].distance(EDGE_LINE[0])));
        return back.lerp(edge, across).add(0, 0, front * (RIDGE * thinner * section(across, RIDGE_AT, SHARP_AT, HOLLOW) + above));
    }

    /** They sweep back from the crescent, smaller towards its point. */
    private void fangs() {
        for (int i = 0; i < 5; i++) {
            float k = 0.20f + 0.135f * i;
            float size = 1 - 0.13f * i;
            int row = Math.round(k * ROWS);
            Vector3f ahead = vers(BACK[row - 2], BACK[row + 2]);
            Vector3f out = v(-ahead.y, ahead.x, 0);
            Vector3f root = new Vector3f(BACK[row]).sub(new Vector3f(out).mul(0.045f)).add(new Vector3f(ahead).mul(0.030f * size));
            Vector3f[] fang = line(24, root, place(root, ahead, out, -0.022f * size, 0.070f * size), place(root, ahead, out, -0.080f * size, 0.130f * size), place(root, ahead, out, -0.185f * size, 0.180f * size));
            round(STEEL, fang, at -> v(0, 0, 1), t -> 0.076f * size * (float) Math.pow(1 - t, 1.45) + 0.0004f, t -> 0.0145f * (1 - t) + 0.0004f, 14);
        }
    }

    private static Vector3f place(Vector3f from, Vector3f ahead, Vector3f out, float along, float far) {
        return new Vector3f(from).add(new Vector3f(ahead).mul(along)).add(new Vector3f(out).mul(far));
    }

    /** A vein of ruby between two threads of gold, flames at the root, then only etched ones. */
    private void engraving() {
        for (int face = -1; face <= 1; face += 2) {
            int front = face;
            Function<Float, Float> wide = k -> 0.034f * (1 - 0.80f * k) * Mth.clamp(9 * k, 0.25f, 1);
            surface(RUBY, grid(80, 4, (k, across) -> on(0.11f + 0.77f * k, 0.36f + (2 * across - 1) * wide.apply(k), across == 0 || across == 1 ? 0 : 0.0022f, front)), false);
            for (float side : new float[] {-1.45f, 1.45f}) {
                stroke(GOLD, 0.0030f, front, 80, k -> 0.09f + 0.82f * k, k -> 0.36f + side * wide.apply(k));
            }
            stroke(GOLD, 0.0034f, front, 90, k -> 0.07f + 0.86f * k, k -> SHARP_AT - 0.035f);
            for (int i = 0; i < 9; i++) {
                float from = 0.10f + 0.080f * i;
                int matter = i < 4 ? GOLD : ETCHED;
                stroke(matter, 0.0030f - 0.0002f * i, front, 14, k -> from + 0.085f * k, k -> 0.63f - 0.13f * k + 0.035f * Mth.sin(Mth.TWO_PI * k));
                stroke(matter, 0.0024f - 0.0002f * i, front, 10, k -> from + 0.028f + 0.050f * k, k -> 0.60f - 0.035f * k + 0.028f * Mth.sin(Mth.PI * k));
            }
        }
    }

    private void stroke(int matter, float half, int front, int steps, Function<Float, Float> along, Function<Float, Float> across) {
        round(matter, ligne(steps, k -> on(along.apply(k), across.apply(k), 0.0004f, front)), at -> v(0, 0, front), k -> half * (0.25f + 0.75f * Mth.sin(Mth.PI * (0.06f + 0.90f * k))), k -> 0.7f * half, 8);
    }

    // ------------------------------------------------------------------ what holds it

    private static float radius(float y) {
        return Mth.lerp((y - BUTT) / (TOP - BUTT), THICK, THIN);
    }

    private void shaft() {
        surface(EBONY, grid(40, ROUND, (k, across) -> {
            float y = Mth.lerp(k, BUTT, TOP);
            return v(radius(y) * Mth.cos(Mth.TWO_PI * across), y, radius(y) * Mth.sin(Mth.TWO_PI * across));
        }), true);
        wound(dyed(SILK, 0x7A1422), -0.42f, 0.02f, 26, ROUND, 1, 0.0028f, k -> 0.0305f);
        for (float y : new float[] {-0.96f, -0.88f, -0.51f, -0.43f, 0.03f, 0.11f, 0.42f, 0.50f}) {
            float at = radius(y);
            turned(GOLD, ROUND, 1, y - 0.010f, at - 0.004f, y - 0.010f, at + 0.0040f, y - 0.004f, at + 0.0065f, y + 0.004f, at + 0.0065f, y + 0.010f, at + 0.0040f, y + 0.010f, at - 0.004f);
        }
        coil(-0.87f, -0.52f);
        coil(0.12f, 0.41f);
        turned(NIGHT, ROUND, 1, -1.030f, 0.028f, -1.030f, 0.0370f, -1.040f, 0.0395f, -1.060f, 0.0360f, -1.130f, 0.0350f, -1.142f, 0.0420f, -1.158f, 0.0420f, -1.170f, 0.0330f, -1.230f, 0.0210f, -1.330f, 0);
        turned(GOLD, ROUND, 1, -1.136f, 0.034f, -1.140f, 0.0435f, -1.150f, 0.0455f, -1.160f, 0.0435f, -1.164f, 0.034f);
        turned(NIGHT, ROUND, 1, 0.745f, 0.026f, 0.745f, 0.0350f, 0.760f, 0.0375f, 0.800f, 0.0345f, 1.060f, 0.0345f, 1.085f, 0.0400f, 1.105f, 0.0400f, 1.125f, 0.0300f, 1.140f, 0.018f);
        turned(GOLD, ROUND, 1, 1.082f, 0.034f, 1.086f, 0.0415f, 1.095f, 0.0435f, 1.104f, 0.0415f, 1.108f, 0.034f);
    }

    private void coil(float low, float high) {
        for (int start = 0; start < 2; start++) {
            float from = Mth.PI * start;
            round(GOLD, ligne(80, k -> {
                float y = Mth.lerp(k, low, high);
                float angle = from + Mth.TWO_PI * 2 * k;
                return v(radius(y) * Mth.cos(angle), y, radius(y) * Mth.sin(angle));
            }), at -> v(at.x, 0, at.z), k -> 0.0034f, k -> 0.0026f, 8);
        }
    }

    /** It can thrust too. */
    private void point() {
        doubleEdged(1.125f, 1.38f, 30, k -> 0.040f * (k < 0.3f ? 0.45f + 0.55f * smooth(k / 0.3f) : 1 - (float) Math.pow((k - 0.3f) / 0.7f, 1.35)), 0.0160f);
    }

    /** The crest of the lineage: flames of old gold around a ruby. */
    private void crest() {
        Plate crest = Plate.mirrored(CREST, 0.0430f, 0, 0.128f, 0.026f, 0.092f, 0.066f, 0.122f, 0.092f, 0.072f, 0.074f, 0.016f, 0.082f, -0.034f, 0.046f, -0.070f, 0.028f, -0.122f, 0, -0.176f);
        plate(crest, NIGHT, GOLD, 0.0060f);
        raised(crest, GOLD, 0.0052f, line(22, v(0.012, CREST - 0.135, 0), v(0.030, CREST - 0.075, 0), v(0.058, CREST - 0.036, 0), v(0.054, CREST + 0.020, 0), v(0.072, CREST + 0.072, 0)));
        raised(crest, GOLD, 0.0042f, line(18, v(0.036, CREST + 0.040, 0), v(0.030, CREST + 0.070, 0), v(0.048, CREST + 0.094, 0)));
        raised(crest, GOLD, 0.0038f, line(18, v(0.006, CREST - 0.098, 0), v(0.018, CREST - 0.070, 0), v(0.012, CREST - 0.050, 0)));
        jewel(RUBY, GOLD, 0, CREST, 0.0440f, 0.0270f, 0.0370f);
        jewel(RUBY, GOLD, 0, CREST + 0.076f, 0.0400f, 0.0095f, 0.0150f);
    }
}
