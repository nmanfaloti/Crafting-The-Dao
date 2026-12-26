package net.ctd.ctdmod.client.forge.weapon;

import java.util.function.Function;

import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The mortal scythe: the varnished shaft of the spear, bent back under its head, and a long crescent of steel, wide at its foot, hooked back to who holds it, its edge inside the curve. */
final class PlainScythe extends PlainWeapon {
    private static final float BUTT = -1.10f, SHAFT_TOP = 0.44f, THICK = 0.0300f, THIN = 0.0265f;
    private static final int SIDES = 18, ROWS = 90;
    private static final float RIDGE = 0.0175f, RIDGE_AT = 0.13f, RIDGE_FROM = 0.0195f, FULL = 0.150f, HOLLOW = 0.62f;
    /** Under the head, the shaft bends back so that the blade opens ahead: how much, in radians, how long that takes, how much more the blade opens on its head, and where the head begins on its own axis. */
    private static final float BEND = 0.26f, NECK = 0.36f, OPEN = 0.21f, HEAD_LOW = 0.690f;
    /** The foot of the blade, from the head to where its edge begins: three parts of its back, and the scallops of its underside, which meet in fangs. */
    private static final Vector3f[][] FOOT_BACK = {
            {v(-0.000, 1.021, 0), v(0.015, 1.019, 0), v(0.029, 1.017, 0)},
            {v(0.029, 1.017, 0), v(0.044, 1.016, 0), v(0.063, 1.013, 0), v(0.086, 1.009, 0)},
            {v(0.086, 1.009, 0), v(0.101, 1.005, 0), v(0.113, 1.003, 0)}};
    private static final Vector3f[][] FOOT_LOW = {
            {v(0.004, 0.712, 0), v(0.034, 0.718, 0), v(0.059, 0.727, 0)},
            {v(0.059, 0.727, 0), v(0.059, 0.768, 0), v(0.080, 0.801, 0), v(0.135, 0.813, 0)},
            {v(0.135, 0.813, 0), v(0.115, 0.829, 0), v(0.111, 0.849, 0)}};
    private static final Vector3f[] RIVETS = {v(0.061, 0.941, 0), v(0.061, 0.849, 0)};
    private static final Vector3f[] HOOK = {v(0.007, 0.739, 0), v(0.086, 0.718, 0), v(0.191, 0.733, 0)};
    /** The crescent from there to its point: its back, where its sharpened part begins, and its edge. */
    private static final Vector3f[] BACK = {v(0.113, 1.003, 0), v(0.127, 1.000, 0), v(0.169, 0.992, 0), v(0.238, 0.975, 0), v(0.302, 0.955, 0), v(0.402, 0.915, 0), v(0.505, 0.862, 0), v(0.674, 0.737, 0), v(0.821, 0.574, 0), v(0.937, 0.385, 0), v(1.020, 0.185, 0), v(1.071, 0.006, 0)};
    private static final Vector3f[] BORDER = {v(0.111, 0.855, 0), v(0.121, 0.883, 0), v(0.171, 0.905, 0), v(0.238, 0.893, 0), v(0.302, 0.868, 0), v(0.390, 0.828, 0), v(0.500, 0.769, 0), v(0.644, 0.670, 0), v(0.773, 0.548, 0), v(0.890, 0.396, 0), v(0.991, 0.211, 0), v(1.071, 0.006, 0)};
    private static final Vector3f[] EDGE_LINE = {v(0.111, 0.849, 0), v(0.136, 0.850, 0), v(0.191, 0.851, 0), v(0.256, 0.828, 0), v(0.324, 0.798, 0), v(0.406, 0.760, 0), v(0.521, 0.701, 0), v(0.642, 0.623, 0), v(0.754, 0.526, 0), v(0.853, 0.406, 0), v(0.955, 0.237, 0), v(1.071, 0.006, 0)};

    /** The two sides of what burns: the whole blade, from the shaft to its point. */
    private Vector3f[] burningBack, burningEdge;

    PlainScythe() {
        longueur = 1.14f;
        largeur = 1.21f;
        surface(WOOD, grid(12, SIDES, (k, across) -> {
            float radius = Mth.lerp(k, THICK, THIN);
            return v(radius * Mth.cos(Mth.TWO_PI * across), Mth.lerp(k, BUTT, SHAFT_TOP), radius * Mth.sin(Mth.TWO_PI * across));
        }), true);
        turned(IRON, SIDES, 1, -1.000f, 0.0290f, -1.000f, 0.0340f, -1.005f, 0.0360f, -1.017f, 0.0360f, -1.022f, 0.0335f, -1.105f, 0.0330f, -1.113f, 0.0365f, -1.126f, 0.0365f,
                -1.136f, 0.0310f, -1.165f, 0.0160f, -1.178f, 0);
        wound(CORD, -0.42f, 0.02f, 24, 14, 1, 0.0028f, k -> 0.0300f);
        ring(-0.428f, 0.0350f);
        ring(0.028f, 0.0350f);
        neck();
        horsehair(SHAFT_TOP - 0.038f, THIN, 0.16f, 72);
        repere = new Matrix4f().translate(bent(1)).rotateZ(BEND).translate(0, -HEAD_LOW, 0);
        head();
        repere.translate(0, 0.9f, 0).rotateZ(OPEN).translate(0, -0.9f, 0);
        foot();
        crescent();
        repere = null;
    }

    /** A place on the bent part of the shaft. */
    private static Vector3f bent(float k) {
        float radius = NECK / BEND;
        return v(radius * (Mth.cos(BEND * k) - 1), SHAFT_TOP + radius * Mth.sin(BEND * k), 0);
    }

    /** A sleeve of iron, slim in its middle. */
    private void neck() {
        turned(IRON, SIDES, 1, SHAFT_TOP - 0.030f, 0.0265f, SHAFT_TOP - 0.030f, 0.0320f, SHAFT_TOP - 0.022f, 0.0335f, SHAFT_TOP, 0.0320f);
        Function<Float, Float> size = k -> 0.0295f + 0.0030f * (2 * k - 1) * (2 * k - 1);
        round(IRON, ligne(24, k -> bent(k)), at -> v(0, 0, 1), size, size, SIDES);
        ring(SHAFT_TOP, 0.0390f);
    }

    private void foot() {
        for (int part = 0; part < FOOT_BACK.length; part++) {
            Vector3f[] back = through(FOOT_BACK[part], 6);
            Vector3f[] low = through(FOOT_LOW[part], 6);
            Vector3f[] inside = new Vector3f[back.length];
            for (int i = 0; i < back.length; i++) {
                inside[i] = new Vector3f(back[i]).lerp(low[i], part < 2 ? 0.93f : Mth.lerp((float) i / (back.length - 1), 0.93f, 0.98f));
            }
            body(back, inside, low);
            strips(IRON, back, low, inside, low, i -> 0f, i -> 1f, HOLLOW, 0);
        }
        round(IRON, line(16, HOOK), at -> v(0, 0, 1), k -> 0.020f * (1 - k * k), k -> 0.013f * (1 - k * k), 8);
        for (int front = -1; front <= 1; front += 2) {
            for (Vector3f at : RIVETS) {
                rivetHead(BRASS, new Vector3f(at).add(0, 0, front * RIDGE * 0.92f), v(0, 0, front), 0.0110f);
            }
        }
    }

    private void crescent() {
        Vector3f[] back = through(BACK, 9);
        Vector3f[] border = through(BORDER, 9);
        Vector3f[] edge = through(EDGE_LINE, 9);
        body(back, border, edge);
        strips(EDGE, back, edge, border, edge, i -> 0f, i -> 1f, HOLLOW, 0);
        burningBack = burning(FOOT_BACK[0][0], back);
        burningEdge = burning(new Vector3f(FOOT_BACK[0][0]).sub(0, back[0].distance(edge[0]), 0), edge);
    }

    /** One side of the blade, from the shaft on, where the head holds it. */
    private Vector3f[] burning(Vector3f foot, Vector3f[] side) {
        Vector3f[] out = new Vector3f[side.length + 1];
        out[0] = repere.transformPosition(new Vector3f(foot));
        for (int i = 0; i < side.length; i++) {
            out[i + 1] = repere.transformPosition(new Vector3f(side[i]));
        }
        return out;
    }

    /** The blade burns, not the shaft. */
    @Override
    FlameSheath.Silhouette silhouette(float low, int rows) {
        return FlameSheath.Silhouette.curved(burningBack, burningEdge, RIDGE, rows);
    }

    /** The body of the blade, from a thin back over a ridge to where something else begins. */
    private void body(Vector3f[] back, Vector3f[] border, Vector3f[] edge) {
        Function<Integer, Float> ridge = i -> Math.min(RIDGE_AT, RIDGE_FROM / Math.max(RIDGE_FROM, back[i].distance(border[i])));
        strips(IRON, back, edge, back, border, i -> 0f, ridge, 0.25f, 1);
        strips(IRON, back, edge, back, border, ridge, i -> 1f, 1, HOLLOW);
        surface(IRON, grid(back.length - 1, 1, (k, across) -> {
            int i = Math.round(k * (back.length - 1));
            return new Vector3f(back[i]).add(0, 0, (2 * across - 1) * 0.25f * thick(back[i], edge[i]));
        }), false);
    }

    /** Both faces between two parts of the way from a line to another, with their thickness there, 1 for the ridge. {@code back} and {@code edge} tell how wide the blade is. */
    private void strips(int matter, Vector3f[] back, Vector3f[] edge, Vector3f[] from, Vector3f[] to, Function<Integer, Float> start, Function<Integer, Float> end, float high, float low) {
        for (int front = -1; front <= 1; front += 2) {
            int side = front;
            surface(matter, grid(from.length - 1, 1, (k, across) -> {
                int i = Math.round(k * (from.length - 1));
                return new Vector3f(from[i]).lerp(to[i], Mth.lerp(across, start.apply(i), end.apply(i))).add(0, 0, side * Mth.lerp(across, high, low) * thick(back[i], edge[i]));
            }), false);
        }
    }

    /** The blade gets thinner with its width. */
    private static float thick(Vector3f back, Vector3f edge) {
        return RIDGE * Math.min(1, back.distance(edge) / FULL);
    }

    private static Vector3f[] through(Vector3f[] places, int steps) {
        return line((places.length - 1) * steps, places);
    }

    /** It holds the shaft and the foot of the blade. */
    private void head() {
        turned(IRON, SIDES, 1, 0.680f, 0.0265f, 0.680f, 0.0350f, 0.690f, 0.0365f, 0.715f, 0.0345f, 0.725f, 0.0390f, 1.020f, 0.0375f, 1.032f, 0.0330f, 1.044f, 0.0330f, 1.054f, 0.0370f,
                1.066f, 0.0370f, 1.074f, 0.0320f, 1.110f, 0.0150f, 1.140f, 0);
        ring(0.706f, 0.0425f);
        ring(1.018f, 0.0430f);
    }

    private void ring(float y, float radius) {
        turned(BRASS, SIDES, 1, y - 0.009f, radius - 0.008f, y - 0.009f, radius - 0.002f, y - 0.004f, radius, y + 0.004f, radius, y + 0.009f, radius - 0.002f, y + 0.009f, radius - 0.008f);
    }
}
