package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;

/** The mortal sword: a straight jian with two bright edges and a dark groove, a thick winged guard of gold and a handle wound with leather. */
final class PlainSword extends PlainWeapon {
    private static final float LOW = 0.01f, POINT = 0.96f, TIP = 1.16f;
    private static final float WIDE = 0.068f, NARROWED = 0.058f, THICK = 0.022f, HOLLOW = 0.40f;

    private static final float HANDLE_LOW = -0.325f, HANDLE_HIGH = -0.045f, HANDLE_WIDE = 0.034f, HANDLE_DEEP = 0.030f;
    private static final int TURNS = 6;

    PlainSword() {
        longueur = TIP;
        largeur = 2 * WIDE;
        blade(section(LOW, WIDE, THICK, HOLLOW), section(0.78f, NARROWED + 0.002f, THICK, HOLLOW), section(0.86f, NARROWED, THICK, 1),
                section(POINT, NARROWED, THICK, 1), section(TIP, 0, 0, 1));
        guard();
        wound(LEATHER, HANDLE_LOW, HANDLE_HIGH, TURNS, HANDLE_WIDE, HANDLE_DEEP);
        pommel();
        tassel();
    }

    /** A block that holds the blade, and two wings that rise to a thicker end. */
    private void guard() {
        block(BRASS, 0, 0.005f, 0, 0.060f, 0.052f, 0.048f, 0.014f);
        tone = DARK;
        block(BRASS, 0, 0.005f, 0, 0.026f, 0.026f, 0.056f, 0.008f);
        tone = 1;
        for (int side = -1; side <= 1; side += 2) {
            Matrix4f wing = new Matrix4f().translation(side * 0.05f, -0.004f, 0).rotateZ(side * (float) Math.toRadians(-76));
            piece(BRASS, wing, slice(0, 0.026f, 0.032f, 0.008f), slice(0.085f, 0.020f, 0.026f, 0.007f));
            tone = LIGHT;
            piece(BRASS, wing, slice(0.080f, 0.028f, 0.032f, 0.008f), slice(0.088f, 0.034f, 0.036f, 0.010f), slice(0.118f, 0.034f, 0.036f, 0.010f), slice(0.130f, 0.022f, 0.026f, 0.008f));
            tone = 1;
        }
    }

    private void pommel() {
        tone = DARK;
        block(BRASS, 0, -0.335f, 0, 0.034f, 0.014f, 0.032f, 0.008f);
        tone = 1;
        block(BRASS, 0, -0.383f, 0, 0.048f, 0.040f, 0.042f, 0.016f);
    }

    /** A short one, tied under the pommel. */
    private void tassel() {
        tone = LIGHT;
        block(WOOL, 0, -0.436f, 0, 0.017f, 0.018f, 0.017f, 0.006f);
        tone = DARK;
        block(BRASS, 0, -0.458f, 0, 0.020f, 0.007f, 0.020f, 0.004f);
        for (int i = 0; i < 4; i++) {
            float x = i % 2 * 2 - 1;
            float z = i / 2 * 2 - 1;
            tone = (i == 1 || i == 2) ? DARK : 1;
            lock(v(0.008 * x, -0.460, 0.008 * z), v(0.015 * x, -0.510, 0.015 * z), v(0.012 * x, -0.575 + 0.012 * i, 0.012 * z), 0.020f);
        }
        tone = 1;
    }
}
