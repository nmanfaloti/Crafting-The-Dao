package net.ctd.ctdmod.client.skill;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * A great sleeve along a way: narrow at the arm, wide at its mouth. Its high edge follows the arm, and the cloth falls under it. Here x goes
 * to the right, y ahead and z up, in blocks.
 *
 * @param way   the middle of the arm, at least two points
 * @param wide  half of its mouth, across
 * @param high  the same, up
 * @param root  how wide it is at the arm
 * @param deep  how far its folds go, as a share of its size
 */
record SleeveShape(Vector3f[] way, float wide, float high, float root, float deep) {
    /** Where the soft folds are around it, how wide they are and how deep. None is like the next one. */
    private static final float[][] FOLDS = {{0.42f, 0.24f, -0.8f}, {-0.18f, 0.30f, 1}, {-0.85f, 0.26f, -0.9f}, {-1.75f, 0.42f, 0.55f}, {3.55f, 0.30f, 0.9f}, {2.75f, 0.26f, -0.7f}};
    private static final float RIM = 0.36f;
    private static final float SAGS = 0.24f;
    /** How much the low lip goes ahead of the high one. */
    private static final float CUT = 0.05f;
    /** Under this width, it closes like a purse: flat along its whole length. In blocks. */
    private static final float FLAT = 0.10f;
    /** How egg-shaped its mouth is. */
    private static final float EGG = 0.30f;
    private static final Vector3f UP = new Vector3f(0, 0, 1);
    private static final float STEP = 0.04f;

    /** The middle of it at a share of its length, and its three directions there: ahead, right, up. */
    record Frame(Vector3f middle, Vector3f ahead, Vector3f right, Vector3f up) {
    }

    private Vector3f along(float share) {
        float at = Mth.clamp(share, 0, 1) * (way.length - 1);
        int i = Math.min((int) at, way.length - 2);
        float k = at - i;
        Vector3f a = way[Math.max(0, i - 1)];
        Vector3f b = way[i];
        Vector3f c = way[i + 1];
        Vector3f d = way[Math.min(way.length - 1, i + 2)];
        Vector3f p = new Vector3f();
        for (int axis = 0; axis < 3; axis++) {
            p.setComponent(axis, Mth.catmullrom(k, a.get(axis), b.get(axis), c.get(axis), d.get(axis)));
        }
        return p;
    }

    Frame frame(float share) {
        Vector3f ahead = along(share + STEP).sub(along(share - STEP));
        Vector3f right = new Vector3f(ahead.normalize()).cross(UP).normalize();
        return new Frame(along(share), ahead, right, new Vector3f(right).cross(ahead));
    }

    private static float fold(float angle, float share) {
        float sum = 0;
        for (float[] fold : FOLDS) {
            float middle = fold[0] + 0.45f * (1 - share) * Mth.cos(fold[0]);
            float off = Mth.positiveModulo(angle - middle + Mth.PI, Mth.TWO_PI) - Mth.PI;
            sum += fold[2] * (float) Math.exp(-Mth.square(off / fold[1]));
        }
        return sum * (1 - (1 - RIM) * (float) Math.pow(Math.max(0, (share - 0.45f) / 0.55f), 1.5));
    }

    /** @param out how far over the cloth, in blocks */
    Vector3f at(Frame frame, float angle, float share, float out) {
        float v = (float) Math.pow(share, 0.82);
        float grown = v * v * (3 - 2 * v);
        float shut = 1 - Mth.clamp((wide - 0.02f) / FLAT, 0, 1);
        float w = root + (wide - root) * Mth.lerp(shut, grown, share * share * share * share * share);
        float h = root + (high - root) * grown;
        float cos = Mth.cos(angle);
        float sin = Mth.sin(angle);
        float fold = fold(angle, share) * deep * Math.min(1, share * 1.6f) * Math.max(Math.min(w, h), 0.05f);
        float low = Math.max(0, -sin) * SAGS * Mth.sin(Mth.PI * share) * (h - root);
        return new Vector3f(frame.middle)
                .fma(cos * (w * (1 - EGG * sin * grown) + fold + out), frame.right)
                .fma(sin * (h + 0.35f * fold + out) - (h - root) - low, frame.up)
                .fma(-sin * CUT * share * share * share, frame.ahead);
    }

    /** The middle of the mouth. */
    Vector3f mouth() {
        Frame end = frame(1);
        return at(end, Mth.HALF_PI, 1, 0).lerp(at(end, -Mth.HALF_PI, 1, 0), 0.52f);
    }
}
