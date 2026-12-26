package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** What the {@link PlainKatana} sleeps in: dark lacquered wood that follows the curve of its blade, brass at both ends, and a cord tied under its mouth. */
class PlainScabbard extends PlainWeapon {
    static final float MOUTH = 0.003f, END = 1.262f;
    private static final float WIDE = 0.0520f, DEEP = 0.0310f;
    /** The blade gets narrower on the side of its edge: the wood is a little nearer to its back. */
    private static final float ASIDE = -0.006f;
    /** How square its section is: 1 would be an ellipse. */
    private static final float SQUARE = 0.82f;
    private static final float KNOT = 0.215f;
    private static final int SIDES = 32;

    PlainScabbard() {
        this(Map.of());
    }

    /** The same of other matters. */
    PlainScabbard(Map<Integer, Integer> instead) {
        super(instead);
        longueur = END;
        largeur = WIDE;
        piece(LACQUER, MOUTH, END - 0.075f, 48, 0, 0);
        mouth();
        end();
        cord();
    }

    /** Around the wood, this much above it. */
    static Vector3f around(float y, float across, float above) {
        float angle = Mth.TWO_PI * across;
        float x = Mth.cos(angle);
        float z = Mth.sin(angle);
        return v(PlainKatana.lean(y) + ASIDE + (WIDE + above) * Math.signum(x) * (float) Math.pow(Math.abs(x), SQUARE), y,
                (DEEP + above) * Math.signum(z) * (float) Math.pow(Math.abs(z), SQUARE));
    }

    /** A sleeve from a height to another, and how thick it is at both ends. */
    private void piece(int matter, float low, float high, int rows, float atLow, float atHigh) {
        surface(matter, grid(rows, SIDES, (k, across) -> {
            float y = Mth.lerp(k, low, high);
            return around(y, across, Mth.lerp(k, atLow, atHigh));
        }), true);
    }

    /** Heights and thicknesses, one after the other. */
    void ring(int matter, float... shape) {
        surface(matter, grid(shape.length / 2 - 1, SIDES, (k, across) -> {
            int row = Math.round(k * (shape.length / 2 - 1));
            return around(shape[2 * row], across, shape[2 * row + 1]);
        }), true);
    }

    private void mouth() {
        ring(BRASS, 0.004f, -0.012f, 0.004f, 0.0035f, 0.008f, 0.0055f, 0.040f, 0.0050f, 0.044f, 0.0035f, 0.044f, 0);
        ring(BRASS, 0.158f, 0, 0.158f, 0.0035f, 0.164f, 0.0050f, 0.172f, 0.0035f, 0.172f, 0);
        ring(BRASS, 0.258f, 0, 0.258f, 0.0035f, 0.266f, 0.0050f, 0.272f, 0.0035f, 0.272f, 0);
    }

    /** A cap that closes round over the point. */
    private void end() {
        float low = END - 0.105f;
        ring(BRASS, low, 0, low, 0.0035f, low + 0.006f, 0.0045f, low + 0.030f, 0.0040f);
        surface(BRASS, grid(14, SIDES, (k, across) -> {
            float round = Mth.clamp((k - 0.55f) / 0.45f, 0, 1);
            Vector3f out = around(Mth.lerp(k, low + 0.030f, END), across, 0.0040f);
            float middle = PlainKatana.lean(out.y) + ASIDE;
            float left = Mth.sqrt(Math.max(0, 1 - round * round));
            return v(middle + (out.x - middle) * left, out.y, out.z * left);
        }), true);
    }

    /** Wound flat under the mouth, then a loop and two ends that hang towards the back of the blade: down, when it is worn. */
    private void cord() {
        int turns = 9;
        int rows = 4 * turns;
        float[] along = new float[rows + 1];
        for (int i = 0; i <= rows; i++) {
            along[i] = i / 4f;
        }
        surface(CORD, grid(rows, SIDES, (k, across) -> around(Mth.lerp(k, 0.176f, 0.254f), across, 0.0025f + 0.0045f * Mth.abs(Mth.sin(Mth.PI * k * turns)))), true, along);
        float side = DEEP + 0.010f;
        float back = PlainKatana.lean(KNOT) - WIDE;
        for (int way = -1; way <= 1; way += 2) {
            strand(line(18, v(back + 0.030, KNOT, side), v(back - 0.045, KNOT + way * 0.055, side + 0.012), v(back - 0.115, KNOT + way * 0.040, side + 0.006), v(back - 0.135, KNOT, side + 0.004)));
            strand(line(18, v(back + 0.030, KNOT, side), v(back - 0.040, KNOT + way * 0.020, side + 0.022), v(back - 0.150, KNOT + way * 0.030, side + 0.014), v(back - 0.215, KNOT + way * 0.022, side + 0.010)));
        }
        rivetHead(BRASS, v(back + 0.030, KNOT, side - 0.002), v(0, 0, 1), 0.017f);
    }

    private void strand(Vector3f[] path) {
        bound(path, at -> v(0, 0, 1), 0.0058f, 0.0050f, 16, 0.0016f);
    }
}
