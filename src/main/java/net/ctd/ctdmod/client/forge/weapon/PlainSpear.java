package net.ctd.ctdmod.client.forge.weapon;

import net.minecraft.util.Mth;

/** The mortal spear: a qiang with a stout shaft of wood, a broad leaf of steel on its socket, and a tuft of red wool. */
final class PlainSpear extends PlainWeapon {
    private static final float BUTT = -1.15f, SHAFT_TOP = 0.52f, LEAF_LOW = 0.64f, TIP = 1.10f;
    private static final float SHAFT = 0.036f, SHAFT_CUT = 0.013f;
    private static final float BELLY = 0.092f, THICK = 0.020f, RIDGE = 1.7f;

    private static final float WOOL_TIE = 0.480f, WOOL_LENGTH = 0.21f;
    private static final int LOCKS = 8;

    PlainSpear() {
        longueur = TIP;
        largeur = 2 * BELLY;
        piece(WOOD, slice(BUTT, SHAFT, SHAFT, SHAFT_CUT), slice(SHAFT_TOP, SHAFT, SHAFT, SHAFT_CUT));
        for (float y : new float[] {-0.80f, 0.22f}) {
            wound(LEATHER, y - 0.045f, y + 0.045f, 3, SHAFT + 0.007f, SHAFT + 0.007f);
        }
        butt();
        head();
        wool();
    }

    /** What stands on the ground. */
    private void butt() {
        piece(IRON, slice(-1.20f, 0.044f, 0.044f, 0.014f), slice(-1.06f, 0.044f, 0.044f, 0.014f));
        tone = LIGHT;
        block(IRON, 0, -1.060f, 0, 0.052f, 0.018f, 0.052f, 0.012f);
        tone = DARK;
        piece(IRON, slice(-1.275f, 0.012f, 0.012f, 0.004f), slice(-1.20f, 0.034f, 0.034f, 0.011f));
        tone = 1;
    }

    /** The socket where the shaft goes in, then the leaf: a belly near its root and a long point. */
    private void head() {
        piece(IRON, slice(0.49f, 0.046f, 0.046f, 0.015f), slice(0.60f, 0.038f, 0.036f, 0.012f), slice(0.70f, 0.020f, 0.024f, 0.007f));
        tone = LIGHT;
        block(IRON, 0, 0.610f, 0, 0.048f, 0.016f, 0.046f, 0.012f);
        tone = 1;
        blade(section(LEAF_LOW, 0.022f, THICK, RIDGE), section(0.745f, BELLY, THICK, RIDGE), section(0.80f, BELLY, THICK, RIDGE), section(0.96f, 0.058f, THICK, RIDGE), section(TIP, 0, 0, 1));
    }

    private void wool() {
        tone = LIGHT;
        block(BRASS, 0, WOOL_TIE + 0.012f, 0, 0.054f, 0.018f, 0.054f, 0.014f);
        for (int i = 0; i < LOCKS; i++) {
            float turn = Mth.TWO_PI * i / LOCKS;
            float x = Mth.cos(turn);
            float z = Mth.sin(turn);
            float length = WOOL_LENGTH * (i % 2 == 0 ? 1 : 0.82f);
            tone = i % 2 == 0 ? 1 : DARK;
            lock(v(0.036 * x, WOOL_TIE, 0.036 * z), v(0.070 * x, WOOL_TIE - 0.45 * length, 0.070 * z), v(0.062 * x, WOOL_TIE - length, 0.062 * z), 0.034f);
        }
        tone = 1;
    }
}
