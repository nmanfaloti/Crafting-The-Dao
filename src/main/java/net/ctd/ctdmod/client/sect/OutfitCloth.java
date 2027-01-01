package net.ctd.ctdmod.client.sect;

import org.joml.Vector3f;

import net.minecraft.util.Mth;

/** How cloth that hangs under the waist goes with the chest, the legs and the shins. All of it is known from a body at rest. */
final class OutfitCloth {
    /** What it follows, in the order of its shares. */
    static final Joint[] FOLLOWS = {Joint.CHEST, Joint.LEG_R, Joint.LEG_L, Joint.SHIN_R, Joint.SHIN_L};

    /** Where, from the neck, cloth starts to go with the legs, and where it does all the way; the same for the shins. In pixels. */
    static final float WAIST = 11.5f;
    private static final float HIPS = 14.5f;
    private static final float KNEES = 18.5f;
    private static final float CALVES = 21.5f;
    /** A knee that bends pushes the cloth before it: how far, over how much of the leg around it, from which depth of the body. In pixels. */
    private static final float PUSH = 1.6f;
    private static final float PUSHED = 5;
    private static final float KNEE = 18.5f;
    private static final float BEFORE = -2;
    /** How far from the middle cloth goes with one leg only, in pixels. */
    private static final float ONE_LEG = 2.5f;
    /** A cape hangs behind the legs: from how far it starts to follow them less, how far it does the least, and how much it does then. */
    private static final float BEHIND = 3.5f;
    private static final float FAR_BEHIND = 6;
    private static final float LOOSE = 0.35f;

    private OutfitCloth() {
    }

    /** The share each of {@link #FOLLOWS} has of a point, in pixels. Together they make 1. */
    static float[] shares(Vector3f point) {
        float legs = smooth(point.y, WAIST, HIPS) * Mth.lerp(smooth(point.z, BEHIND, FAR_BEHIND), 1, LOOSE);
        float shins = smooth(point.y, KNEES, CALVES);
        float left = left(point);
        return new float[] {1 - legs, legs * (1 - left) * (1 - shins), legs * left * (1 - shins), legs * (1 - left) * shins, legs * left * shins};
    }

    /** How far, in blocks, a point in pixels is pushed forward by the right knee when it bends all the way, and by the left one. */
    static float[] pushes(Vector3f point) {
        float push = smooth(point.y, WAIST, HIPS) == 0 ? 0 : PUSH / 16 * smooth(point.z, 0, BEFORE) * (1 - smooth(Math.abs(point.y - KNEE), 0, PUSHED));
        float left = left(point);
        return new float[] {push * (1 - left), push * left};
    }

    private static float left(Vector3f point) {
        return smooth(point.x, -ONE_LEG, ONE_LEG);
    }

    private static float smooth(float value, float from, float to) {
        return (float) Mth.smoothstep(Mth.clamp((value - from) / (to - from), 0, 1));
    }
}
