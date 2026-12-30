package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The swords one flies on: broad enough to stand on, one for each grade. Their point goes ahead, their tassel trails behind. */
final class FlyingSword extends SectWeapon {
    private static final int SILVER = dyed(METAL, 0xD2DAE6), DULL = dyed(METAL, 0x6E7480), BRONZE = dyed(METAL, 0x9C7440), GOLD = dyed(METAL, 0xE4B64C), DEEP_GOLD = dyed(METAL, 0xA87424);
    private static final int JADE_GREEN = dyed(JADE, 0x3FA878), DARK_JADE = dyed(PAINT, 0x123C2C), LIVING_JADE = dyed(SPIRIT_GEM, 0x38E08C);
    private static final int NIGHT = dyed(PAINT, 0x142850), LIVING_AZURE = dyed(SPIRIT_GEM, 0x38A8FF), CLEAR_AZURE = dyed(GEM, 0x6CC4FF);
    private static final int IVORY = dyed(PAINT, 0xF4ECDE);
    private static final float LOW = 0.02f, GUARD = -0.014f;

    /** Seen from afar, what is smaller than this is one point. In blocks. */
    private static final float POINT = 0.012f;

    /** Which points of the sword become one: those of the same matter and the same side, in the same small cube. */
    private record Spot(int x, int y, int z, int matter, boolean front) {
    }

    /** The point that stands for each spot, or null for the whole sword. */
    @Nullable
    private final Map<Spot, Vector3f> spots;

    private FlyingSword(boolean isFar, int steel, int edge, int tassel) {
        this(isFar, Map.of(STEEL, dyed(METAL, steel), EDGE, dyed(METAL, edge), HAIR, dyed(TRESS, tassel)));
    }

    private FlyingSword(boolean isFar, Map<Integer, Integer> instead) {
        super(instead);
        spots = isFar ? new HashMap<>() : null;
    }

    /** From afar, what has shrunk to a line or a point is left out. */
    @Override
    void quad(int kind, float length, Vector3f[] corners, Vector3f[] normals, float[] uv) {
        if (spots == null) {
            super.quad(kind, length, corners, normals, uv);
            return;
        }
        Vector3f[] kept = new Vector3f[corners.length];
        for (int i = 0; i < corners.length; i++) {
            Vector3f at = corners[i];
            kept[i] = spots.computeIfAbsent(new Spot(Mth.floor(at.x / POINT), Mth.floor(at.y / POINT), Mth.floor(at.z / POINT), matiere, normals[i].z >= 0), any -> new Vector3f(at));
        }
        if (Stream.of(kept).distinct().count() > 2) {
            super.quad(kind, length, kept, normals, uv);
        }
    }

    /** Broad iron, clouds of bronze: what a sect lends to its disciples. */
    static FlyingSword mortal(boolean isFar) {
        FlyingSword sword = new FlyingSword(isFar, 0xBCC4D2, 0xEAF0FA, 0xA82A24);
        sword.blade(LOW, 1.17f, 0.0170f, outline(0.066f, 0.86f, 0, 1, 0.06f, 0.90f, 0.75f, 0.90f, 0.86f, 0.96f));
        sword.drawn(DULL, k -> 0.0130f * (1 - 0.55f * k), 0.0001f, v(0, 0.10, 0), v(0, 0.40, 0), v(0, 0.92, 0));
        sword.borders(BRONZE, 0.0012f, 0.030f, 0.94f);
        for (int i = 0; i < 4; i++) {
            float y = 0.24f + 0.16f * i;
            sword.chased(BRONZE, 0.0020f, 0.0006f, volute(0.0085f, y, 0.0062f, -Mth.HALF_PI, 1.1f, 0, y - 0.040f, 0.004f, y - 0.018f));
        }
        sword.collar(BRONZE, 0.066f, 0.046f);
        Plate guard = Plate.mirrored(GUARD, 0.0285f, 0, 0.034f, 0.040f, 0.024f, 0.078f, 0.042f, 0.120f, 0.040f, 0.138f, 0.010f, 0.116f, -0.016f, 0.074f, -0.014f, 0.040f, -0.032f, 0, -0.040f);
        sword.plate(guard, DULL, BRONZE, 0.0050f);
        sword.raised(guard, BRONZE, 0.0040f, volute(0.108f, GUARD + 0.012f, 0.017f, Mth.HALF_PI, -1.3f, 0.018f, GUARD - 0.014f, 0.058f, GUARD + 0.004f));
        sword.jewel(dyed(GEM, 0x9A2A22), BRONZE, 0, GUARD - 0.002f, 0.0270f, 0.0150f, 0.0170f);
        sword.ferrule(DULL, BRONZE, -0.082f, -0.052f, 0.0320f);
        sword.wound(dyed(SILK, 0x4A3222), -0.340f, -0.080f, 24, SIDES, FLAT, 0.0028f, k -> 0.0270f);
        sword.ferrule(DULL, BRONZE, -0.364f, -0.338f, 0.0320f);
        sword.hangingRing(BRONZE, -0.404f, 0.036f, 0.0105f);
        sword.tassel(v(0, -0.440, 0), v(0.006, -0.486, 0.002), 0.170f, 40);
        return sword;
    }

    /** Steel with a heart of jade, the Dipper on its blade, leaves of bamboo for a guard. */
    static FlyingSword earthly(boolean isFar) {
        FlyingSword sword = new FlyingSword(isFar, 0xC0DCCC, 0xEEFCF4, 0x2C9A66);
        sword.blade(LOW, 1.20f, 0.0175f, outline(0.070f, 0.84f, 0, 1, 0.07f, 0.80f, 0.16f, 0.88f, 0.70f, 0.92f, 0.84f, 1.02f));
        sword.drawn(DARK_JADE, k -> 0.0225f * (1 - 0.62f * k * k), 0.0002f, v(0, 0.20, 0), v(0, 0.55, 0), v(0, 1.00, 0));
        sword.borders(BRONZE, 0.0011f, 0.040f, 0.98f);
        sword.rim(GOLD, 0.0240f, 0.62f, 0.20f, 1.00f, 0.0014f);
        float[] stars = {-0.008f, 0.300f, 0.010f, 0.390f, -0.006f, 0.480f, 0.004f, 0.570f, 0.012f, 0.680f, -0.008f, 0.760f, -0.002f, 0.880f};
        Vector3f[] places = new Vector3f[stars.length / 2];
        for (int i = 0; i < places.length; i++) {
            places[i] = v(stars[2 * i], stars[2 * i + 1], 0);
        }
        sword.engraved(LIVING_JADE, 0.0016f, 0.0010f, broken(places));
        for (Vector3f star : places) {
            sword.stamp(GOLD, star.x, star.y, 0.0018f, angle -> 0.0088f);
            sword.stamp(LIVING_JADE, star.x, star.y, 0.0034f, angle -> 0.0062f);
        }
        sword.collar(BRONZE, 0.070f, 0.052f);
        sword.tongue(DARK_JADE, GOLD, 0.190f, 0.044f, 0.20f);
        sword.jewel(LIVING_JADE, GOLD, 0, 0.098f, 0.0185f, 0.0095f, 0.0160f);
        Plate guard = Plate.mirrored(GUARD, 0.0290f, 0, 0.036f, 0.044f, 0.030f, 0.080f, 0.020f, 0.086f, -0.006f, 0.052f, -0.026f, 0, -0.046f);
        for (int side = -1; side <= 1; side += 2) {
            sword.leaf(JADE_GREEN, GOLD, 0.0200f, 0.0110f, v(side * 0.050, GUARD - 0.004, 0), v(side * 0.120, GUARD + 0.004, 0), v(side * 0.196, GUARD + 0.072, 0));
            sword.leaf(JADE_GREEN, GOLD, 0.0170f, 0.0100f, v(side * 0.050, GUARD + 0.012, 0), v(side * 0.102, GUARD + 0.040, 0), v(side * 0.134, GUARD + 0.124, 0));
            sword.leaf(JADE_GREEN, GOLD, 0.0150f, 0.0095f, v(side * 0.046, GUARD - 0.014, 0), v(side * 0.104, GUARD - 0.032, 0), v(side * 0.170, GUARD - 0.020, 0));
        }
        sword.plate(guard, DARK_JADE, GOLD, 0.0050f);
        sword.raised(guard, GOLD, 0.0034f, volute(0.056f, GUARD, 0.013f, Mth.HALF_PI, -1.2f, 0.014f, GUARD - 0.028f, 0.036f, GUARD + 0.010f));
        sword.jewel(LIVING_JADE, GOLD, 0, GUARD - 0.002f, 0.0275f, 0.0165f, 0.0200f);
        sword.ferrule(BRONZE, GOLD, -0.088f, -0.058f, 0.0325f);
        for (int i = 0; i < 3; i++) {                                              // joints of bamboo
            float top = -0.086f - 0.086f * i;
            sword.grip(JADE_GREEN, top - 0.086f, top, 0.0275f);
            sword.turned(JADE_GREEN, SIDES, FLAT, top - 0.090f, 0.0275f, top - 0.086f, 0.0325f, top - 0.082f, 0.0275f);
        }
        sword.ferrule(BRONZE, GOLD, -0.370f, -0.342f, 0.0325f);
        sword.hangingRing(JADE_GREEN, -0.414f, 0.042f, 0.0130f);
        sword.bead(GOLD, v(0, -0.466, 0), 0.0105f, 0.0105f, 0.0105f);
        sword.tassel(v(0, -0.470, 0), v(0.006, -0.512, 0.002), 0.185f, 44);
        return sword;
    }

    /** A blade split by a river of light, the wings of a crane. */
    static FlyingSword heavenly(boolean isFar) {
        FlyingSword sword = new FlyingSword(isFar, 0xC4D8F8, 0xF8FCFF, 0x4A9CE8);
        sword.blade(LOW, 1.25f, 0.0180f, outline(0.072f, 0.80f, 0, 1, 0.08f, 0.70f, 0.16f, 0.86f, 0.52f, 0.82f, 0.66f, 1.04f, 0.80f, 0.98f));
        sword.drawn(NIGHT, k -> 0.0190f * (1 - 0.70f * k * k), 0.0002f, v(0, 0.22, 0), v(0, 0.60, 0), v(0, 1.06, 0));
        sword.drawn(LIVING_AZURE, k -> 0.0085f * (1 - 0.70f * k), 0.0024f, v(0, 0.25, 0), v(0, 0.60, 0), v(0, 1.03, 0));
        sword.rim(SILVER, 0.0200f, 0.70f, 0.22f, 1.06f, 0.0015f);
        for (int i = 0; i < 5; i++) {
            float y = 0.32f + 0.130f * i;
            sword.chased(SILVER, 0.0015f, 0.0005f, volute(0.0350f, y + 0.030f, 0.0075f, Mth.PI, -1.1f, 0.021f, y - 0.026f, 0.024f, y + 0.006f));
        }
        sword.collar(SILVER, 0.072f, 0.054f);
        sword.tongue(NIGHT, SILVER, 0.215f, 0.044f, 0.24f);
        sword.chased(SILVER, 0.0024f, 0.0020f, line(20, v(0.004, 0.180, 0), v(0.016, 0.140, 0), v(0.008, 0.110, 0), v(0.026, 0.070, 0)));
        sword.jewel(LIVING_AZURE, SILVER, 0, 0.092f, 0.0190f, 0.0085f, 0.0190f);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 5; i++) {                                          // from the long feather outside to the short one along the blade
                float in = i * 0.030f;
                float shorter = 1 - 0.12f * i;
                sword.leaf(i % 2 == 0 ? SILVER : CLEAR_AZURE, SILVER, 0.0150f, 0.0105f - 0.0008f * i, v(side * (0.050 - 0.2 * in), GUARD + 0.002 + 0.08 * in, 0.0012 * i),
                        v(side * (0.150 - 0.9 * in) * shorter, GUARD + 0.010 + 0.30 * in, 0.0012 * i), v(side * (0.236 - 1.05 * in), GUARD + 0.120 * shorter + 0.55 * in, 0.0012 * i));
            }
        }
        Plate guard = Plate.mirrored(GUARD, 0.0300f, 0, 0.044f, 0.030f, 0.034f, 0.066f, 0.030f, 0.088f, 0.006f, 0.060f, -0.022f, 0.030f, -0.034f, 0, -0.060f);
        sword.plate(guard, NIGHT, SILVER, 0.0050f);
        sword.raised(guard, SILVER, 0.0036f, volute(0.058f, GUARD + 0.006f, 0.014f, Mth.HALF_PI, -1.3f, 0.010f, GUARD - 0.044f, 0.030f, GUARD - 0.012f));
        sword.jewel(LIVING_AZURE, SILVER, 0, GUARD - 0.002f, 0.0290f, 0.0175f, 0.0230f);
        sword.ferrule(NIGHT, SILVER, -0.096f, -0.066f, 0.0325f);
        sword.laces(dyed(PAINT, 0xC4D4EA), dyed(SILK, 0x1C3A70), -0.342f, -0.094f);
        sword.ferrule(NIGHT, SILVER, -0.368f, -0.340f, 0.0325f);
        for (int side = -1; side <= 1; side += 2) {                                 // a moon open backwards
            sword.leaf(SILVER, SILVER, 0.0140f, 0.0120f, v(0, -0.384, 0), v(side * 0.052, -0.406, 0), v(side * 0.050, -0.474, 0));
            sword.tassel(v(side * 0.030, -0.400, 0), v(side * 0.030, -0.480, 0.002), 0.170f, 26);
        }
        sword.jewel(LIVING_AZURE, SILVER, 0, -0.398f, 0.0110f, 0.0150f, 0.0180f);
        return sword;
    }

    /** Long and slender white steel that opens in two points at its guard, a line of gold in its middle, two horns of gold. */
    static FlyingSword divine(boolean isFar) {
        FlyingSword sword = new FlyingSword(isFar, 0xF1ECE2, 0xFFFFFF, 0xB01C1C);
        float points = 0.060f;                                                      // how far the two points are, on the way to the tip
        sword.blade(0.030f, 1.506f, 0.0175f, k -> k < points ? 0.106f * Mth.lerp(k / points, 0.40f, 1)
                : (0.050f + 0.056f * (float) Math.exp((points - k) / 0.055f)) * (1 - (float) Math.pow(Mth.clamp((k - 0.78f) / 0.22f, 0, 1), 1.8)));
        for (int side = -1; side <= 1; side += 2) {                                 // the hollow of the blade
            sword.drawn(DEEP_GOLD, k -> 0.0014f, 0.0016f, v(side * 0.070, 0.150, 0), v(side * 0.034, 0.330, 0), v(side * 0.029, 0.800, 0), v(side * 0.031, 1.170, 0), v(0, 1.420, 0));
        }
        sword.drawn(GOLD, k -> Mth.lerp(k, 0.0150f, 0.0080f), 0.0036f, v(0, 0.260, 0), v(0, 0.700, 0), v(0, 1.260, 0), v(0, 1.290, 0));
        for (int side = -1; side <= 1; side += 2) {
            sword.leaf(GOLD, DEEP_GOLD, 0.0215f, 0.0190f, v(side * -0.030, GUARD - 0.040, 0), v(side * 0.076, GUARD - 0.022, 0), v(side * 0.134, GUARD + 0.092, 0));
        }
        Plate guard = Plate.angular(GUARD, 0.0290f, 0, 0.370f, 0.015f, 0.310f, 0.021f, 0.240f, 0.036f, 0.172f, 0.070f, 0.120f, 0.050f, 0.088f, 0.088f, 0.070f, 0.060f, 0.034f, 0.046f, 0, 0.034f, -0.030f, 0.029f, -0.056f, 0, -0.062f);
        sword.plate(guard, DEEP_GOLD, GOLD, 0.0052f);
        sword.raised(guard, GOLD, 0.0042f, line(20, v(0.016, GUARD + 0.040, 0), v(0.034, GUARD + 0.082, 0), v(0.058, GUARD + 0.112, 0)));
        sword.raised(guard, GOLD, 0.0042f, line(20, v(0.018, GUARD + 0.012, 0), v(0.044, GUARD + 0.038, 0), v(0.074, GUARD + 0.062, 0)));
        sword.raised(guard, GOLD, 0.0040f, line(20, v(0.010, GUARD + 0.070, 0), v(0.020, GUARD + 0.160, 0), v(0.006, GUARD + 0.340, 0)));
        sword.jewel(IVORY, GOLD, 0, GUARD + 0.012f, 0.0300f, 0.0125f, 0.0300f);
        sword.ferrule(GOLD, GOLD, -0.092f, -0.066f, 0.0285f);
        for (int i = 0; i < 5; i++) {
            float top = -0.090f - 0.051f * i;
            sword.grip(IVORY, top - 0.051f, top, 0.0245f);
            sword.turned(DEEP_GOLD, SIDES, FLAT, top - 0.054f, 0.0245f, top - 0.051f, 0.0268f, top - 0.048f, 0.0245f);
        }
        sword.ferrule(GOLD, GOLD, -0.366f, -0.338f, 0.0290f);
        Plate pommel = Plate.angular(-0.432f, 0.0250f, 0, 0.070f, 0.030f, 0.070f, 0.024f, 0.040f, 0.046f, 0.018f, 0.040f, -0.016f, 0.026f, -0.026f, 0.034f, -0.050f, 0.018f, -0.076f, 0, -0.088f);
        sword.plate(pommel, DEEP_GOLD, GOLD, 0.0056f);
        sword.raised(pommel, GOLD, 0.0040f, line(18, v(0.004, -0.374, 0), v(0.026, -0.416, 0), v(0.004, -0.456, 0)));
        sword.raised(pommel, GOLD, 0.0036f, line(18, v(0.004, -0.456, 0), v(0.018, -0.482, 0), v(0.002, -0.508, 0)));
        sword.jewel(IVORY, GOLD, 0, -0.415f, 0.0250f, 0.0085f, 0.0150f);
        return sword;
    }

    // ------------------------------------------------------------------ pieces

    /** Through shares of the half width, each told after its height from 0 to 1; from {@code point} it draws in to the tip. */
    private static Function<Float, Float> outline(float wide, float point, float... places) {
        int last = places.length / 2 - 1;
        return k -> {
            int i = 0;
            while (i < last - 1 && k > places[2 * i + 2]) {
                i++;
            }
            float t = smooth((k - places[2 * i]) / (places[2 * i + 2] - places[2 * i]));
            float along = Mth.lerp(t, places[2 * i + 1], places[2 * i + 3]);
            return wide * along * (1 - (float) Math.pow(Mth.clamp((k - point) / (1 - point), 0, 1), 1.7));
        };
    }

    /** A fine line along both sides of the blade. */
    private void borders(int matter, float half, float aside, float high) {
        for (int side = -1; side <= 1; side += 2) {
            drawn(matter, k -> half, 0.0004f, v(side * aside, 0.08, 0), v(side * 0.96 * aside, 0.5 * high, 0), v(side * 0.80 * aside, high, 0));
        }
    }

    /** The edge of what is laid along the middle of the blade, that narrows as it goes. */
    private void rim(int matter, float half, float narrows, float low, float high, float thick) {
        chased(matter, thick, 0.0008f, ligne(40, k -> v(half * (1 - narrows * k * k), Mth.lerp(k, low, high), 0)));
        engraved(matter, thick, 0.0008f, line(8, v(-half, low, 0), v(0, low - 0.020, 0), v(half, low, 0)));
    }

    /** A flat blade of metal or stone with a raised vein, from its foot to its point. */
    private void leaf(int matter, int vein, float wide, float deep, Vector3f... places) {
        Vector3f[] way = line(22, places);
        Function<Float, Float> size = k -> (float) Math.pow(Mth.sin(Mth.PI * Mth.lerp(k, 0.22f, 1)), 0.8);
        round(matter, way, at -> v(0, 0, 1), k -> wide * size.apply(k), k -> deep * size.apply(k), 12);
        for (int side = -1; side <= 1; side += 2) {
            int front = side;
            round(vein, ligne(way.length - 1, k -> {
                Vector3f at = way[Math.round(k * (way.length - 1))];
                return v(at.x, at.y, at.z + front * 0.92f * deep * size.apply(k));
            }), at -> v(0, 0, front), k -> 0.0022f * size.apply(k), k -> 0.0022f * size.apply(k), 6);
        }
    }
}
