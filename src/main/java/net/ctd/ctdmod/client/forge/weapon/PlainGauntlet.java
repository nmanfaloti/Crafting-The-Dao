package net.ctd.ctdmod.client.forge.weapon;

/**
 * The mortal gauntlet: a leather glove closed in a fist, under thick plates of steel. A right hand, its knuckles towards +y and its back
 * towards +z; the left one is its mirror. It wraps the arm of a player, a box half {@link #ARM} wide that ends at {@link #ARM_END}.
 */
final class PlainGauntlet extends PlainWeapon {
    /** The arm with its sleeve, seen from the model. */
    static final float ARM = 0.1172f, ARM_END = 0.1297f;

    /** It ends just before the elbow: longer, it would go through a bent arm. */
    private static final float CUFF = -0.34f, WRIST = -0.12f, FIST = 0.145f;
    private static final float CUFF_WIDE = 0.152f, HAND_WIDE = 0.131f, CUT = 0.022f;

    private static final int FINGERS = 4;
    private static final float FINGER_GAP = 0.066f, FINGER = 0.030f;
    /** How far each finger reaches, from the index. */
    private static final float[] REACH = {0.000f, 0.010f, 0.004f, -0.008f};

    PlainGauntlet() {
        longueur = 0.19f;
        largeur = 2 * CUFF_WIDE;
        piece(LEATHER, slice(CUFF, CUFF_WIDE, CUFF_WIDE, CUT), slice(WRIST, HAND_WIDE, HAND_WIDE, CUT), slice(FIST, HAND_WIDE, HAND_WIDE, CUT));
        cuff();
        backPlates();
        for (int i = 0; i < FINGERS; i++) {
            finger((i - (FINGERS - 1) / 2f) * FINGER_GAP, REACH[i]);
        }
        thumb();
    }

    /** Steel around the forearm, between two borders. */
    private void cuff() {
        piece(STEEL, slice(CUFF + 0.03f, 0.166f, 0.166f, 0.030f), slice(WRIST - 0.03f, 0.147f, 0.147f, 0.028f));
        tone = LIGHT;
        piece(IRON, slice(CUFF, 0.170f, 0.170f, 0.030f), slice(CUFF + 0.008f, 0.178f, 0.178f, 0.032f), slice(CUFF + 0.036f, 0.178f, 0.178f, 0.032f), slice(CUFF + 0.044f, 0.170f, 0.170f, 0.030f));
        piece(IRON, slice(WRIST - 0.036f, 0.148f, 0.148f, 0.028f), slice(WRIST - 0.030f, 0.155f, 0.155f, 0.030f), slice(WRIST - 0.012f, 0.155f, 0.155f, 0.030f), slice(WRIST - 0.006f, 0.148f, 0.148f, 0.028f));
        tone = 1;
        block(BRASS, 0, -0.225f, 0.160f, 0.040f, 0.040f, 0.016f, 0.012f);
    }

    /** Two plates on the back of the hand, the nearer to the fingers over the other. */
    private void backPlates() {
        tone = DARK;
        block(STEEL, 0, -0.045f, 0.128f, 0.122f, 0.058f, 0.028f, 0.012f);
        tone = 1;
        block(STEEL, 0, 0.050f, 0.132f, 0.130f, 0.055f, 0.036f, 0.014f);
    }

    /** Folded over the front of the fist, with a stud of steel that strikes. */
    private void finger(float x, float reach) {
        float front = FIST + reach;
        block(LEATHER, x, front, 0.005f, FINGER, 0.040f, 0.118f, 0.010f);
        tone = DARK;
        block(LEATHER, x, 0.085f, -0.142f, FINGER, 0.062f, 0.026f, 0.010f);
        tone = 1;
        block(STEEL, x, front + 0.018f, -0.015f, FINGER + 0.001f, 0.032f, 0.046f, 0.010f);
        block(EDGE, x, front + 0.010f, 0.108f, FINGER + 0.002f, 0.046f, 0.044f, 0.015f);
    }

    /** It locks the fist, across the first two fingers. */
    private void thumb() {
        tone = LIGHT;
        block(LEATHER, -0.146f, -0.005f, -0.085f, 0.028f, 0.062f, 0.070f, 0.012f);
        block(LEATHER, -0.085f, 0.055f, -0.180f, 0.082f, 0.032f, 0.026f, 0.012f);
        tone = 1;
        block(STEEL, -0.092f, 0.055f, -0.197f, 0.046f, 0.027f, 0.020f, 0.010f);
    }
}
