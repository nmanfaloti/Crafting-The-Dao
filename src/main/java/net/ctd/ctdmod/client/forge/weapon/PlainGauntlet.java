package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;
import java.util.function.Function;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The mortal gauntlet: a leather glove closed in a fist, under plates of steel. A right hand, its knuckles towards +y and its back towards +z;
 * the left one is its mirror. It wraps the arm of a player, a box half {@link #ARM} wide that ends at {@link #ARM_END}.
 */
class PlainGauntlet extends PlainWeapon {
    /** The arm with its sleeve, seen from the model. */
    static final float ARM = 0.1172f, ARM_END = 0.1297f;

    /** It ends just before the elbow: longer, it would go through a bent arm. */
    static final float CUFF = -0.34f, WRIST = -0.135f, FIST = 0.134f;
    /** Half widths of the leather at the cuff and at the hand, and how round its corners are. */
    private static final float CUFF_WIDE = 0.146f, HAND_WIDE = 0.1295f, CORNER = 0.036f;
    private static final int CORNER_STEPS = 4;

    private static final float PLATE = 0.013f, PLATE_LIFT = 0.006f, ROLL = 0.0062f, KEEL_WIDE = 0.026f, LAP = 0.0065f;
    private static final float[] STRAPS = {-0.292f, -0.196f};
    private static final float STRAP_TALL = 0.017f, STRAP_LIFT = 0.005f;

    private static final int FINGERS = 4;
    private static final float FINGER_GAP = 0.0655f, FINGER_WIDE = 0.0345f, FINGER_DEEP = 0.031f;
    private static final int FINGER_SIDES = 14;
    /** How far each finger reaches, from the index. */
    private static final float[] REACH = {0.000f, 0.007f, 0.003f, -0.007f};

    PlainGauntlet() {
        this(Map.of(), true);
    }

    /** The same one, made of other matters, with a plate on its forearm or not. */
    PlainGauntlet(Map<Integer, Integer> instead, boolean plated) {
        super(instead);
        longueur = 0.17f;
        largeur = 2 * CUFF_WIDE;
        glove();
        if (plated) {
            straps();
            forearmPlate();
        }
        handPlates();
        for (int i = 0; i < FINGERS; i++) {
            finger((i - (FINGERS - 1) / 2f) * FINGER_GAP, REACH[i]);
        }
        thumb();
    }

    // ------------------------------------------------------------------ leather

    /** Half width of the leather at a height. */
    private static float wide(float y) {
        float k = Mth.clamp((y - WRIST) / (CUFF - WRIST), 0, 1);
        return Mth.lerp((float) Math.pow(k, 1.4), HAND_WIDE, CUFF_WIDE);
    }

    /** Point of a box with round corners, {@code lift} outside the leather; {@code turn} goes once around, 0 being the middle of the palm. */
    static Vector3f box(float y, float turn, float lift) {
        float half = wide(y) + lift;
        float corner = CORNER + lift;
        float straight = half - corner;
        float at = turn * 4 + 0.5f;                                                // which side, and where on it
        int side = Mth.floor(at);
        float along = at - side;
        float bend = corner * Mth.HALF_PI;
        float whole = 2 * straight + bend;
        float walked = along * whole - bend / 2;
        float out;
        float aside;
        if (walked < 0 || walked > 2 * straight) {
            float angle = (walked < 0 ? walked : walked - 2 * straight) / corner;
            out = straight + corner * Mth.cos(angle);
            aside = (walked < 0 ? -straight : straight) + corner * Mth.sin(angle);
        } else {
            out = half;
            aside = walked - straight;
        }
        float quarter = side * Mth.HALF_PI;
        return v(-aside * Mth.cos(quarter) - out * Mth.sin(quarter), y, -out * Mth.cos(quarter) + aside * Mth.sin(quarter));
    }

    /** Places around the box where it has to be cut to follow its corners. */
    private static float[] turns(float from, float to) {
        int cuts = 4 * (2 * CORNER_STEPS + 4);
        return larges(Math.round((to - from) * cuts), k -> Mth.lerp(k, from, to));
    }

    Vector3f[][] wrap(float[] heights, float[] lifts, float from, float to) {
        float[] turns = turns(from, to);
        Vector3f[][] points = new Vector3f[heights.length][turns.length];
        for (int i = 0; i < heights.length; i++) {
            for (int j = 0; j < turns.length; j++) {
                points[i][j] = box(heights[i], turns[j], lifts[i]);
            }
        }
        return points;
    }

    private void glove() {
        int rows = 30;
        float[] heights = larges(rows, k -> Mth.lerp(k, CUFF, FIST));
        surface(LEATHER, wrap(heights, larges(rows, k -> fold(Mth.lerp(k, CUFF, FIST))), 0, 1), true);
        cap(FIST, FIST + 0.004f, 0.90f);
        cap(CUFF, CUFF + 0.03f, 0.84f);                                            // the dark inside, where the arm goes in
        ring(LEATHER, CUFF, 0.002f, 0.0085f);
    }

    /** The leather creases where the wrist bends, between the two plates. */
    private static float fold(float y) {
        float near = (y - WRIST) / 0.035f;
        return near * near > 1 ? 0 : 0.0022f * (1 + Mth.cos(near * 3 * Mth.PI)) * (1 - near * near);
    }

    private void cap(float rim, float middle, float inner) {
        float[] turns = turns(0, 1);
        surface(LEATHER, grid(2, turns.length - 1, (k, across) -> {
            Vector3f edge = box(rim, turns[Math.round(across * (turns.length - 1))], 0);
            float size = k == 0 ? 1 : k < 0.75f ? inner : 0;
            return v(edge.x * size, k == 0 ? rim : middle, edge.z * size);
        }), true);
    }

    /** A roll all around the box. */
    void ring(int matter, float y, float lift, float radius) {
        float[] turns = turns(0, 1);
        roll(matter, larges(turns.length - 1, k -> y), turns, lift, radius);
    }

    private void roll(int matter, float[] heights, float[] turns, float lift, float radius) {
        Vector3f[] line = new Vector3f[turns.length];
        for (int i = 0; i < turns.length; i++) {
            line[i] = box(heights[i], turns[i], lift);
        }
        round(matter, line, at -> v(0, 1, 0), k -> radius, k -> radius, 8);
    }

    /** They hold the plate of the forearm, and close under it. */
    private void straps() {
        tone = 0.55f;
        for (float y : STRAPS) {
            float[] heights = {y - STRAP_TALL, y - STRAP_TALL, y + STRAP_TALL, y + STRAP_TALL};
            surface(LEATHER, wrap(heights, new float[] {0, STRAP_LIFT, STRAP_LIFT, 0}, 0, 1), true);
            float z = -wide(y) - STRAP_LIFT - 0.003f;
            float w = 0.021f;
            float h = STRAP_TALL + 0.006f;
            thread(BRASS, 0.0045f, 6, v(-w, y - h, z), v(-w, y + h, z), v(w, y + h, z), v(w, y - h, z), v(-w, y - h, z), v(-w, y + h, z));
            thread(BRASS, 0.0035f, 6, v(-w, y, z - 0.004), v(w + 0.004, y, z - 0.004));
        }
        tone = 1;
    }

    // ------------------------------------------------------------------ steel

    /** Between which turns a plate covers the back of the arm and its sides. */
    private static final float ROUND_FROM = 0.185f, ROUND_TO = 1 - ROUND_FROM;

    private void forearmPlate() {
        float low = CUFF + 0.022f;
        float high = WRIST - 0.030f;
        int rows = 10;
        Vector3f[][] plate = wrap(larges(rows, k -> Mth.lerp(k, low, high)), larges(rows, k -> PLATE), ROUND_FROM, ROUND_TO);
        ridge(plate, 0.011f, 0.011f);
        sheet(STEEL, plate, PLATE - 0.001f);
        rim(plate[0]);
        rim(plate[rows]);
        for (float y : STRAPS) {
            for (float turn : new float[] {ROUND_FROM + 0.022f, ROUND_TO - 0.022f}) {
                rivetHead(BRASS, box(y, turn, PLATE), v(turn < 0.5f ? -1 : 1, 0, 0), 0.0095f);
            }
        }
    }

    /** Swells the middle of a plate, with a sharper keel along it, which makes it stiff. */
    private static void ridge(Vector3f[][] plate, float tall, float keel) {
        for (Vector3f[] row : plate) {
            for (Vector3f point : row) {
                if (point.z > 0) {
                    float near = Math.max(0, 1 - Math.abs(point.x) / 0.105f);
                    point.z += tall * near + keel * Math.max(0, 1 - Math.abs(point.x) / KEEL_WIDE);
                }
            }
        }
    }

    /** The rolled border of a plate. */
    private void rim(Vector3f[] line) {
        round(STEEL, line, at -> v(0, 1, 0), k -> ROLL, k -> ROLL, 8);
    }

    /** Three lames on the back of the hand, each one over the next, so that it can bend. */
    private void handPlates() {
        float[] lows = {-0.100f, -0.040f, 0.020f};
        float tall = 0.068f;
        for (int i = 0; i < lows.length; i++) {
            float lift = PLATE + LAP * i;
            float low = lows[i];
            Vector3f[][] plate = wrap(larges(4, k -> low + tall * k), larges(4, k -> lift - LAP * k), 0.300f, 0.700f);
            ridge(plate, 0.008f, 0);
            sheet(STEEL, plate, lift - 0.002f);
            for (int side = -1; side <= 1; side += 2) {
                rivetHead(BRASS, box(low + 0.020f, 0.5f + side * 0.185f, lift - 0.001f), v(side, 0, 0), 0.0075f);
            }
        }
    }

    // ------------------------------------------------------------------ fingers

    private static final Vector3f HEART = v(0, 0.01, 0);

    /** Folded: over the front of the fist, then back under the palm. */
    private void finger(float x, float reach) {
        float front = 0.137f + reach;
        float under = -0.143f;
        Vector3f[] line = line(26, v(x, 0.085, 0.108), v(x, front - 0.012, 0.098), v(x, front, 0.050), v(x, front, -0.070), v(x, front - 0.020, -0.128), v(x, 0.070, under - 0.004), v(x, 0.015, under),
                v(x, -0.022, -0.122), v(x, -0.024, -0.100));
        Function<Vector3f, Vector3f> away = at -> v(0, at.y - 0.055, at.z * 0.9);
        round(LEATHER, line, away, k -> FINGER_WIDE * joints(k), k -> FINGER_DEEP * joints(k), FINGER_SIDES);
        knuckle(x, front);
        guard(v(x, front, 0.052), v(x, front + 0.001, -0.010), v(x, front - 0.001, -0.076), v(0, 1, 0));
        guard(v(x, 0.098, under - 0.002), v(x, 0.066, under - 0.004), v(x, 0.034, under - 0.002), v(0, 0, -1));
    }

    /** A little thicker at each joint, round at both ends. */
    private static float joints(float k) {
        float end = Math.min(1, Math.min(k, 1 - k) / 0.05f);
        return (0.97f + 0.035f * Mth.cos(k * 6 * Mth.PI)) * Mth.sqrt(0.02f + 0.98f * end);
    }

    /** A bent plate on one bone of a finger. */
    private void guard(Vector3f from, Vector3f middle, Vector3f to, Vector3f up) {
        sheet(STEEL, around(line(6, from, middle, to), at -> up, k -> FINGER_WIDE + 0.0005f, k -> FINGER_DEEP + 0.007f + 0.002f * Mth.sin(Mth.PI * k), 10, 1.12f), 0.009f);
    }

    /** The cap that strikes, at the root of a finger. */
    private void knuckle(float x, float front) {
        Vector3f middle = v(x, front - 0.022, 0.108);
        Vector3f out = v(0, 0.72, 0.70).normalize();
        Vector3f along = v(0, out.z, -out.y);
        surface(STEEL, grid(8, 18, (k, across) -> {
            float lean = Mth.HALF_PI * k;
            float angle = Mth.TWO_PI * across;
            float flat = (float) Math.pow(Mth.cos(lean), 0.8);
            return new Vector3f(middle).add(0.0322f * flat * Mth.cos(angle), 0, 0).add(new Vector3f(along).mul(0.046f * flat * Mth.sin(angle))).add(new Vector3f(out).mul(0.046f * Mth.sin(lean)));
        }), true);
    }

    /** It locks the fist, across the first two fingers. */
    private void thumb() {
        Vector3f root = v(-0.118, -0.085, -0.040);
        Vector3f base = v(-0.150, -0.030, -0.075);
        Vector3f joint = v(-0.147, 0.030, -0.140);
        Vector3f bend = v(-0.105, 0.062, -0.186);
        Vector3f tip = v(-0.020, 0.070, -0.197);
        Function<Vector3f, Vector3f> away = at -> new Vector3f(at).sub(HEART);
        round(LEATHER, line(24, root, base, joint, bend, v(-0.060, 0.070, -0.196), tip), away, k -> 0.0345f * joints(k), k -> 0.031f * joints(k), FINGER_SIDES);
        sheet(STEEL, around(line(6, v(-0.152, -0.022, -0.082), v(-0.152, 0.012, -0.120), v(-0.140, 0.038, -0.152)), away, k -> 0.035f, k -> 0.038f, 10, 1.12f), 0.009f);
        sheet(STEEL, around(line(6, v(-0.100, 0.064, -0.188), v(-0.070, 0.069, -0.196), v(-0.038, 0.070, -0.198)), away, k -> 0.035f, k -> 0.038f, 10, 1.12f), 0.009f);
    }
}
