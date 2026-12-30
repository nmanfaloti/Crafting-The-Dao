package net.ctd.ctdmod.client.creature;

import net.minecraft.util.Mth;

/**
 * How a four-legged beast goes, as real ones do: it walks, one paw after the other, then trots, two by two across, then gallops, with
 * times when nothing touches the ground. A large beast changes later than a small one, and its strides are longer.
 *
 * @param phase  how many strides it has made; a stride begins when its first hind paw lands
 * @param moves  from 0 when it stands to 1
 * @param trot   from 0 when it walks to 1 when it trots
 * @param gallop from 0 to 1 when it gallops
 * @param reach  how far its body goes in one stride, in pixels of the model
 */
public record Gait(float phase, float moves, float trot, float gallop, float reach) {
    public static final Gait STILL = new Gait(0, 0, 0, 0, 0);

    /** Part of a stride when a paw is on the ground. */
    private static final float WALKS_ON = 0.63f;
    private static final float TROTS_ON = 0.46f;
    private static final float GALLOPS_ON = 0.32f;
    /** Gravity, in blocks and ticks. */
    private static final float WEIGHT = 9.81f / 400;
    /** Moves more slowly than this, in blocks for each tick, only while it sets off. */
    private static final float SETS_OFF = 0.045f;

    /**
     * Where a paw is.
     *
     * @param back   how far behind its place, in pixels
     * @param up     how high it is lifted, from 0 to 1
     * @param curl   how much its wrist hangs, from 0 to 1
     * @param pushes how much it leaves the ground by its toes, from 0 to 1
     * @param bears  how much weight is on it, from 0 to 1
     */
    public record Step(float back, float up, float curl, float pushes, float bears) {
    }

    /** What tells the pace of a beast, small or large: its speed against the length of its legs. */
    private static float haste(float speed, float hip) {
        return speed * speed / (WEIGHT * hip);
    }

    /** How long a stride is at this speed, in blocks for each tick, on legs this long. */
    public static float stride(float speed, float hip) {
        return hip * Math.max(0.9f, 2.3f * (float) Math.pow(haste(speed, hip), 0.3));
    }

    /** How much it would trot at this speed. */
    static float trots(float speed, float hip) {
        return smooth((haste(speed, hip) - 0.4f) / 0.35f);
    }

    static float gallops(float speed, float hip) {
        return smooth((haste(speed, hip) - 1.9f) / 0.7f);
    }

    static float moves(float speed) {
        return Mth.clamp(speed / SETS_OFF, 0, 1);
    }

    public static float smooth(float t) {
        float in = Mth.clamp(t, 0, 1);
        return in * in * (3 - 2 * in);
    }

    /** From -1 to 1, once in a stride, the most at that part of it. */
    public float once(float at) {
        return Mth.cos((phase - at) * Mth.TWO_PI);
    }

    public float twice(float at) {
        return Mth.cos((phase - at) * 2 * Mth.TWO_PI);
    }

    /** 1 when its hind paws come under it as it gallops, -1 when it is stretched. */
    public float gathered() {
        return once(0.95f);
    }

    /** How much higher its back is, in pixels. */
    public float bounce(float walks, float trots, float leaps) {
        float ground = Mth.lerp(trot, walks * twice(0.1f), -trots * twice(TROTS_ON / 2));
        return moves * Mth.lerp(gallop, ground, leaps * gathered());
    }

    /**
     * @param front    whether it is a foreleg
     * @param isFirst  whether it is on the side whose hind paw lands first
     * @param isRotary its forepaws land from the other side as it gallops, as those of cats and dogs, not of horses
     */
    public Step step(boolean front, boolean isFirst, boolean isRotary) {
        float walks = front ? isFirst ? 0.25f : 0.75f : isFirst ? 0 : 0.5f;
        float trots = front ? isFirst ? 0.5f : 1 : isFirst ? 0 : 0.5f;
        float gallops = front ? isFirst == isRotary ? 0.60f : 0.47f : isFirst ? 0 : 0.12f;
        float lands = Mth.lerp(gallop, Mth.lerp(trot, walks, trots), gallops);
        float on = Mth.lerp(gallop, Mth.lerp(trot, WALKS_ON, TROTS_ON), GALLOPS_ON);
        float half = moves * reach * on / 2;
        float part = Mth.positiveModulo(phase - lands, 1);
        if (part < on) {
            float t = part / on;
            float late = Mth.clamp((t - 0.65f) / 0.35f, 0, 1);
            return new Step(half * (2 * t - 1), 0, 0, moves * late * late, Mth.sin(t * Mth.PI));
        }
        // It leaves at the speed of the ground, goes ahead at once, and comes back a little before it lands
        float t = (part - on) / (1 - on);
        float slope = Math.min(2.6f, 2 * (1 - on) / on);
        float t2 = t * t;
        float t3 = t2 * t;
        float back = 2 * (2 * t3 - 3 * t2) + 1 + slope * (2 * t3 - 3 * t2 + t);
        float up = Mth.sin(Mth.PI * (float) Math.pow(t, 0.8));
        return new Step(half * back, moves * up, moves * Mth.sin(Mth.PI * (float) Math.pow(t, 0.6)), moves * Math.max(0, 1 - 4 * t), 0);
    }
}
