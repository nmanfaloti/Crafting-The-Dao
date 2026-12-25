package net.ctd.ctdmod.client.vfx;

import org.joml.Quaternionf;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Turns the parts of a model. */
public final class Joints {
    private Joints() {
    }

    /**
     * Gives a part any rotation. {@code Quaternionf.getEulerAnglesZYX} cannot be used for this: in JOML 1.10.5, the one of the game,
     * it is wrong as soon as the rotation is not around one axis, up to a limb turned the other way round.
     */
    public static void turn(ModelPart part, Quaternionf q) {
        part.setRotation((float) Math.atan2(2 * (q.y * q.z + q.w * q.x), 1 - 2 * (q.x * q.x + q.y * q.y)),
                (float) Math.asin(Mth.clamp(2 * (q.w * q.y - q.x * q.z), -1, 1)),
                (float) Math.atan2(2 * (q.x * q.y + q.w * q.z), 1 - 2 * (q.y * q.y + q.z * q.z)));
    }
}
