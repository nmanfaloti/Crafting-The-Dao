package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.minecraft.util.Mth;

/** The mortal bow: varnished limbs that bend back at their ends, bound with cord, tips of brass. It stands along y and shoots towards +x. */
final class PlainBow extends PlainWeapon {
    /** The upper limb of a strung bow, from the middle of the grip. */
    private static final Vector3f[] LIMB = {v(0, 0, 0), v(0.004, 0.105, 0), v(0.052, 0.240, 0), v(0.058, 0.390, 0), v(-0.010, 0.545, 0), v(-0.110, 0.670, 0), v(-0.140, 0.775, 0), v(-0.085, 0.895, 0)};
    private static final int STEPS = 70;
    /** Where the string leaves the limb when nobody pulls it, and how far it is from the middle of the limb there. */
    private static final int KNEE = 57;
    private static final float KNEE_GAP = 0.022f;
    /** Most the limbs bend, in radians, and where on them that begins and ends. */
    private static final float BEND = 0.62f, BEND_FROM = 0.14f, BEND_TO = 0.62f;
    private static final float STRING = 0.0036f;
    private static final float ARROW = 0.92f;
    /** Half of the wood, for the fire around it. */
    private static final float BURNS = 0.022f;

    private final Vector3f[] limb;
    private final float hum;

    /** @param pull how far the string is pulled, 0 to 1; negative for a bow at rest, without an arrow */
    PlainBow(float pull) {
        this(pull, 0);
    }

    /** @param hum how far aside the string swings after a shot, in blocks; its middle, back or ahead */
    PlainBow(float pull, float hum) {
        this.hum = hum;
        limb = bent(Math.max(0, pull));
        longueur = 0.9f;
        largeur = 0.3f;
        for (int way = -1; way <= 1; way += 2) {
            repere = way < 0 ? new Matrix4f().scale(1, -1, 1) : null;
            limb();
        }
        repere = null;
        grip();
        string(pull);
    }

    private static Vector3f[] bent(float pull) {
        Vector3f[] rest = line(STEPS, LIMB);
        Vector3f[] out = new Vector3f[rest.length];
        out[0] = new Vector3f(rest[0]);
        for (int i = 1; i < rest.length; i++) {
            float k = Mth.clamp(((float) i / STEPS - BEND_FROM) / (BEND_TO - BEND_FROM), 0, 1);
            out[i] = new Vector3f(rest[i]).sub(rest[i - 1]).rotateZ(BEND * pull * k).add(out[i - 1]);
        }
        return out;
    }

    /** The part of the limb between two parts of its length. */
    private Vector3f[] part(float from, float to, int steps) {
        return ligne(steps, k -> at(Mth.lerp(k, from, to)));
    }

    private Vector3f at(float k) {
        float place = Mth.clamp(k, 0, 1) * STEPS;
        int i = Math.min(STEPS - 1, (int) place);
        return new Vector3f(limb[i]).lerp(limb[i + 1], place - i);
    }

    private static Vector3f forward(Vector3f at) {
        return v(1, 0, 0);
    }

    /** Wide and flat where it bends, narrow and deep at its stiff end. */
    private static float wide(float k) {
        return k < 0.30f ? Mth.lerp(k / 0.30f, 0.024f, 0.034f) : k < 0.74f ? Mth.lerp((k - 0.30f) / 0.44f, 0.034f, 0.0165f) : 0.0165f - 0.004f * (k - 0.74f) / 0.26f;
    }

    private static float deep(float k) {
        return k < 0.18f ? Mth.lerp(k / 0.18f, 0.024f, 0.0135f) : k < 0.66f ? 0.0135f : Mth.lerp(Math.min(1, (k - 0.66f) / 0.12f), 0.0135f, 0.0190f) - 0.006f * Math.max(0, (k - 0.78f) / 0.22f);
    }

    private void limb() {
        surface(WOOD, around(part(0.06f, 0.95f, 64), PlainBow::forward, k -> wide(Mth.lerp(k, 0.06f, 0.95f)), k -> deep(Mth.lerp(k, 0.06f, 0.95f)), 20, Mth.PI), true);
        for (float[] cord : new float[][] {{0.165f, 0.205f, 5}, {0.60f, 0.70f, 11}, {0.80f, 0.825f, 3}}) {
            float middle = (cord[0] + cord[1]) / 2;
            bound(part(cord[0], cord[1], (int) cord[2] * 4), PlainBow::forward, wide(middle) + 0.0025f, deep(middle) + 0.0025f, (int) cord[2], 0.0022f);
        }
        tip();
    }

    private void tip() {
        Vector3f[] end = part(0.905f, 1, 14);
        Vector3f last = end[end.length - 1];
        end[end.length - 1] = new Vector3f(last).add(new Vector3f(last).sub(end[end.length - 2]).mul(0.4f));
        round(BRASS, end, PlainBow::forward, k -> 0.0165f * cap(k), k -> 0.0175f * cap(k), 16);
        bound(part(0.940f, 0.966f, 12), PlainBow::forward, 0.0165f, 0.0170f, 3, 0.0030f);
    }

    /** Both limbs burn, from one tip to the other. */
    @Override
    FlameSheath.Silhouette silhouette(float low, int rows) {
        Vector3f[] back = ligne(2 * STEPS, k -> whole(k).sub(BURNS, 0, 0));
        return FlameSheath.Silhouette.curved(back, ligne(2 * STEPS, k -> whole(k).add(BURNS, 0, 0)), BURNS, rows);
    }

    /** A place on the whole wood, from the lower tip to the upper one. */
    private Vector3f whole(float k) {
        Vector3f place = at(Math.abs(2 * k - 1));
        return k < 0.5f ? place.mul(1, -1, 1) : place;
    }

    private static float cap(float k) {
        return (0.90f + 0.18f * (float) Math.exp(-Math.pow((k - 0.10f) / 0.08f, 2))) * Mth.sqrt(Math.max(0, 1 - (float) Math.pow(k, 5)));
    }

    private void grip() {
        tone = 1.3f;
        wound(LEATHER, -0.110f, 0.110f, 9, 24, 1.05f, 0.0022f, k -> 0.0255f + 0.004f * Mth.sin(Mth.PI * k));
        tone = 1;
        for (int way = -1; way <= 1; way += 2) {
            float y = way * 0.114f;
            turned(BRASS, 24, 1.12f, y - 0.008f, 0.020f, y - 0.008f, 0.0275f, y - 0.004f, 0.0300f, y + 0.004f, 0.0300f, y + 0.008f, 0.0275f, y + 0.008f, 0.020f);
        }
    }

    private void string(float pull) {
        Vector3f nock = nock(limb);
        Vector3f knee = knee(limb);
        Vector3f[] rest = bent(0);
        float length = nock(rest).distance(knee(rest)) + knee(rest).y;                  // it does not stretch
        Vector3f middle = v(middle(nock, length), 0, 0);
        boolean leans = Mth.lerp(knee.y / nock.y, middle.x, nock.x) > knee.x;
        if (leans) {
            middle.x = middle(knee, length - nock.distance(knee));
        }
        for (int way = -1; way <= 1; way += 2) {
            repere = way < 0 ? new Matrix4f().scale(1, -1, 1) : null;
            if (leans) {
                strand(hum == 0 ? new Vector3f[] {nock, knee, middle} : hums(nock, middle));
            } else {
                strand(hum == 0 ? new Vector3f[] {nock, middle} : hums(nock, middle));
            }
        }
        repere = null;
        if (pull >= 0) {
            arrow(middle.x);
        }
    }

    private Vector3f[] hums(Vector3f nock, Vector3f middle) {
        return ligne(8, k -> new Vector3f(nock).lerp(middle, k).add(hum * Mth.sin(Mth.HALF_PI * k), 0, 0));
    }

    private static Vector3f nock(Vector3f[] limb) {
        return new Vector3f(limb[Math.round(0.955f * STEPS)]).add(-0.019f, 0, 0);
    }

    private static Vector3f knee(Vector3f[] limb) {
        return new Vector3f(limb[KNEE]).add(-KNEE_GAP, 0, 0);
    }

    /** How far back the middle of the string comes, when so much of it hangs from a place. */
    private static float middle(Vector3f from, float length) {
        return from.x - Mth.sqrt(Math.max(0, length * length - from.y * from.y));
    }

    private void strand(Vector3f... places) {
        float[] along = new float[places.length];
        for (int i = 0; i < along.length; i++) {
            along[i] = 0.5f;
        }
        surface(CORD, around(places, at -> v(0, 0, 1), k -> STRING, k -> STRING, 8, Mth.PI), true, along);
    }

    /** Laid on the string, its head before the grip. */
    private void arrow(float from) {
        repere = new Matrix4f().translate(from, 0, 0.034f).rotateZ(-Mth.HALF_PI);
        shaft(this);
        repere = null;
    }

    /** Along y from its nock. */
    private static void shaft(PlainWeapon arrow) {
        arrow.turned(WOOD, 10, 1, 0, 0, 0, 0.0070f, ARROW, 0.0062f);
        arrow.turned(IRON, 12, 1, ARROW - 0.030f, 0.0070f, ARROW - 0.030f, 0.0100f, ARROW + 0.005f, 0.0085f, ARROW + 0.030f, 0.0040f);
        arrow.doubleEdged(ARROW, ARROW + 0.105f, 16, k -> 0.0205f * (k < 0.25f ? Mth.lerp(k / 0.25f, 0.3f, 1) : 1 - (float) Math.pow((k - 0.25f) / 0.75f, 1.4)), 0.0070f);
        for (int i = 0; i < 3; i++) {
            float angle = Mth.TWO_PI * i / 3 + Mth.HALF_PI;
            arrow.surface(HAIR, grid(10, 1, (k, across) -> {
                float out = 0.006f + across * 0.030f * Mth.sqrt(Math.max(0, Mth.sin(Mth.PI * (float) Math.pow(1 - k, 0.45))));
                return v(out * Mth.cos(angle), 0.030 + 0.130 * k - 0.012 * across, out * Mth.sin(angle));
            }), false);
        }
    }

    /** The arrow alone, along y, its nock at the origin. */
    static final class Arrow extends PlainWeapon {
        Arrow() {
            longueur = 0.9f;
            largeur = 0.05f;
            shaft(this);
        }
    }
}
