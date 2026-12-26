package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.Util;
import net.minecraft.util.Mth;

/** What was asked for and could not be paid: the bar of Qi shows for a moment how much it takes. */
public final class QiShortage {
    private static final int SHOWN_MS = 1800;
    private static final int LEAVES_MS = 500;
    private static final int BEAT_MS = 450;
    /** What a beat takes from its light. */
    private static final float BEAT = 0.3f;

    private static float needed;
    private static long until;

    private QiShortage() {
    }

    /** @param share the part of the whole Qi it takes */
    public static void tell(float share) {
        needed = share;
        until = Util.getMillis() + SHOWN_MS;
    }

    static boolean isTold() {
        return Util.getMillis() < until;
    }

    static float needed() {
        return needed;
    }

    /** How bright it is now, 0 when there is nothing to tell. */
    static float light() {
        float left = Mth.clamp((until - Util.getMillis()) / (float) LEAVES_MS, 0, 1);
        return left * (1 - BEAT + BEAT * UiSkin.onde(BEAT_MS, 0));
    }
}
