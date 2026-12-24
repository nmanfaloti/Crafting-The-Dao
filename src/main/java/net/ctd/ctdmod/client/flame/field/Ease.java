package net.ctd.ctdmod.client.flame.field;

import net.minecraft.util.Mth;

/** Shapes of time shared by the attacks. */
final class Ease {
    private Ease() {
    }

    /** 0 before {@code from}, 1 after {@code to}, smooth in between. */
    static float ramp(float t, float from, float to) {
        float c = Mth.clamp((t - from) / (to - from), 0, 1);
        return c * c * (3 - 2 * c);
    }

    /** Springs up over its size, then settles: 0 to 1. */
    static float spring(float t) {
        float c = Mth.clamp(t, 0, 1) - 1;
        return 1 + 2.2f * c * c * c + 1.2f * c * c;
    }
}
