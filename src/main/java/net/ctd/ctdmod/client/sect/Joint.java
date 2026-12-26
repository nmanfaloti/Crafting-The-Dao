package net.ctd.ctdmod.client.sect;

/**
 * What a point of an outfit can follow, with where it turns in a body at rest: in pixels, in the frame of the models of the game,
 * x to the left, y down from the neck, z back.
 */
enum Joint {
    HEAD(0, 0),
    CHEST(0, 0),
    ARM_R(-5, 2),
    ARM_L(5, 2),
    LEG_R(-1.9f, 12),
    LEG_L(1.9f, 12),
    /** Elbows and knees turn in the middle of their limb. */
    FOREARM_R(-6, 6),
    FOREARM_L(6, 6),
    SHIN_R(-1.9f, 18),
    SHIN_L(1.9f, 18);

    /** The joints a part of the exported outfits follows, in the order of {@code tools/outfits/sects/tailor.py}. */
    static final Joint[] PARTS = {HEAD, CHEST, ARM_R, ARM_L, LEG_R, LEG_L};
    static final Joint[] ALL = values();

    final float x;
    final float y;

    Joint(float x, float y) {
        this.x = x;
        this.y = y;
    }

    /** What bends at the end of this one, or itself. */
    Joint end() {
        return switch (this) {
            case ARM_R -> FOREARM_R;
            case ARM_L -> FOREARM_L;
            case LEG_R -> SHIN_R;
            case LEG_L -> SHIN_L;
            default -> this;
        };
    }
}
