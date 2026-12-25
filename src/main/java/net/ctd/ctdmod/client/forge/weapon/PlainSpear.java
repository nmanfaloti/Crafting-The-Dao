package net.ctd.ctdmod.client.forge.weapon;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The mortal spear: a qiang with a varnished shaft, a leaf of steel on its socket, and red horsehair that stops what runs down the blade. */
final class PlainSpear extends PlainWeapon {
    private static final float BUTT = -1.15f, SHAFT_TOP = 0.50f, LEAF_LOW = 0.655f, TIP = 1.08f;
    /** Radius of the shaft at its butt and under the head. */
    private static final float THICK = 0.0295f, THIN = 0.0255f;
    private static final int SIDES = 18;

    /** Along the leaf, its half width: neck, belly, then a long point. */
    private static final float NECK = 0.017f, BELLY = 0.064f, BELLY_AT = 0.30f, RIDGE = 0.0185f;

    private static final float HAIR_TIE = 0.452f, HAIR_LENGTH = 0.20f;
    private static final int HAIRS = 84;

    PlainSpear() {
        longueur = TIP;
        largeur = 2 * BELLY;
        shaft();
        butt();
        socket();
        doubleEdged(LEAF_LOW, TIP, 40, PlainSpear::halfWidth, RIDGE);
        horsehair();
    }

    private static float halfWidth(float along) {
        if (along < BELLY_AT) {
            float k = along / BELLY_AT;
            return Mth.lerp(k * k * (3 - 2 * k), NECK, BELLY);
        }
        float k = (along - BELLY_AT) / (1 - BELLY_AT);
        return BELLY * (1 - (float) Math.pow(k, 1.45));
    }

    private void shaft() {
        surface(WOOD, grid(12, SIDES, (k, across) -> {
            float radius = Mth.lerp(k, THICK, THIN);
            return v(radius * Mth.cos(Mth.TWO_PI * across), Mth.lerp(k, BUTT, SHAFT_TOP), radius * Mth.sin(Mth.TWO_PI * across));
        }), true);
    }

    /** What stands on the ground. */
    private void butt() {
        turned(IRON, SIDES, 1, -1.045f, 0.0285f, -1.045f, 0.0335f, -1.050f, 0.0355f, -1.062f, 0.0355f, -1.067f, 0.0330f, -1.160f, 0.0325f, -1.168f, 0.0360f, -1.180f, 0.0360f,
                -1.188f, 0.0320f, -1.225f, 0.0190f, -1.243f, 0.0090f, -1.248f, 0);
    }

    /** The shaft goes into it; it narrows and flattens into the leaf. */
    private void socket() {
        turned(IRON, SIDES, 1, 0.462f, 0.025f, 0.462f, 0.0325f, 0.467f, 0.0350f, 0.480f, 0.0350f, 0.485f, 0.0315f, 0.560f, 0.0275f, 0.622f, 0.0205f, 0.632f, 0.0245f, 0.644f, 0.0245f,
                0.652f, 0.0200f, 0.690f, 0.0155f, 0.735f, 0.0060f, 0.750f, 0);
    }

    private void horsehair() {
        wound(CORD, HAIR_TIE - 0.014f, HAIR_TIE + 0.012f, 3, SIDES, 1, 0.003f, k -> 0.0335f);
        for (int i = 0; i < HAIRS; i++) {
            float angle = i * 2.39996f;
            float inside = (float) (i % 3) / 2;                                    // three layers, the outer one shorter
            float length = HAIR_LENGTH * (1 - 0.16f * inside) * (0.90f + 0.16f * alea(i));
            float swell = 0.040f + 0.026f * inside + 0.006f * alea(i + 50);
            float drift = angle + 0.35f * (alea(i + 90) - 0.5f);
            Vector3f root = v(0.029 * Mth.cos(angle), HAIR_TIE, 0.029 * Mth.sin(angle));
            Vector3f belly = v(swell * Mth.cos(angle), HAIR_TIE - 0.40 * length, swell * Mth.sin(angle));
            Vector3f end = v(0.82 * swell * Mth.cos(drift), HAIR_TIE - length, 0.82 * swell * Mth.sin(drift));
            tone = 0.65f + 0.7f * alea(i + 130);
            round(HAIR, line(9, root, belly, end), at -> v(at.x, 0, at.z), k -> 0.0078f * (1 - 0.86f * k * k), k -> 0.0042f * (1 - 0.8f * k), 4);
        }
        tone = 1;
    }
}
