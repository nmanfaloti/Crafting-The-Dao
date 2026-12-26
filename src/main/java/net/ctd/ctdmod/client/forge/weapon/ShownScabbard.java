package net.ctd.ctdmod.client.forge.weapon;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import net.minecraft.Util;
import net.minecraft.util.Mth;

/**
 * The scabbard before the eyes of the one who wears it, in the frame of these eyes. It is there with a blade in it; once the blade is drawn it stays
 * where it was left and falls out of the view, and it comes back along the blade to take it again.
 */
final class ShownScabbard {
    /** Seconds it takes to be gone. */
    private static final float GONE = 0.14f;
    /** Out of the view, in blocks. */
    private static final float BELOW = 1.0f;
    /** Between these depths it comes to the blade, from this much further along it than it should be, in blades. */
    private static final float COMES = 0.25f;
    private static final float MET = 0.65f;
    private static final float FURTHER = 0.9f;

    /** Where the blade was last in it. */
    @Nullable
    private Matrix4f left;
    private boolean drawn;
    private long since;

    /**
     * @param blade where the blade is
     * @return where it is seen, or nothing
     */
    @Nullable
    Matrix4f place(Matrix4f blade, float deep, boolean draws) {
        // a blade about to be drawn is still in it
        boolean out = draws && deep < Scabbard.HOME;
        if (out && !drawn) {
            since = Util.getMillis();
        }
        drawn = out;
        if (out) {
            float gone = (Util.getMillis() - since) / 1000f / GONE;
            left = gone >= 1 ? null : left;
            return left == null ? null : lowered(left, gone * gone);
        }
        if (deep <= COMES) {
            left = null;
            return null;
        }
        left = blade.mul(PlainKatana.slid(1 - deep + FURTHER * (1 - (float) Mth.smoothstep(Math.min(1, (deep - COMES) / (MET - COMES))))), new Matrix4f());
        return left;
    }

    private static Matrix4f lowered(Matrix4f place, float part) {
        return new Matrix4f().translation(0, -BELOW * part, 0).mul(place);
    }
}
