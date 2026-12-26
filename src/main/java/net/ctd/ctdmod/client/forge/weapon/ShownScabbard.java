package net.ctd.ctdmod.client.forge.weapon;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import net.minecraft.Util;
import net.minecraft.util.Mth;

/**
 * The scabbard before the eyes of the one who wears it, in the frame of these eyes. As long as something of the blade is in it, it is around this blade.
 * The blade that is drawn leaves it where it is; it goes out of the view during the blow, and comes back along the blade to take it again.
 */
final class ShownScabbard {
    /** A blade being drawn that is less deep than this no longer moves it. */
    private static final float FREE = 0.55f;
    /** Seconds it stays there, and then takes to be out of the view, this much lower in blocks. */
    private static final float STAYS = 0.12f;
    private static final float GOES = 0.12f;
    private static final float BELOW = 1.0f;
    /** Between these depths it comes to the blade, from this much further along it, in blades. */
    private static final float COMES = 0.25f;
    private static final float MET = 0.6f;
    private static final float FURTHER = 0.9f;

    /** Where the blade was last in it. */
    @Nullable
    private Matrix4f left;
    private boolean free;
    private long since;

    /** @param longer how many times longer than its model the blade is shown  @return where it is seen, or nothing */
    @Nullable
    Matrix4f place(Matrix4f blade, float longer, float deep, boolean draws) {
        boolean out = deep < (draws ? FREE : COMES);
        if (!out) {
            free = false;
            float comes = draws ? 1 : (float) Mth.smoothstep(Math.min(1, (deep - COMES) / (MET - COMES)));
            left = blade.mul(PlainKatana.slid(1 - deep + FURTHER * (1 - comes), longer), new Matrix4f());
            return left;
        }
        if (!free) {
            free = true;
            since = Util.getMillis();
        }
        float gone = Math.max(0, (Util.getMillis() - since) / 1000f - STAYS) / GOES;
        left = gone >= 1 ? null : left;
        return left == null ? null : new Matrix4f().translation(0, -BELOW * gone * gone, 0).mul(left);
    }
}
