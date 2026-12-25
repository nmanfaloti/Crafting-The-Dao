package net.ctd.ctdmod.client.combat.anim;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a weapon with a handle is held before the eyes of the player while no blow is given. In blocks, from the eyes: x to the right, y up, z back.
 *
 * @param hand  the middle of the fist
 * @param blade where the blade goes
 * @param edge  where the cutting edge looks: at the enemy, so that the flat is only seen from the side
 * @param elbow where the forearm comes from: behind the edge, across the handle
 */
record Grip(Vector3f hand, Vector3f blade, Vector3f edge, Vector3f elbow) {
    /** Out of a fight: beside the view, the point up and ahead. */
    static final Grip RELAXED = new Grip(new Vector3f(0.54f, -0.46f, -0.82f), new Vector3f(-0.10f, 0.80f, -0.58f), new Vector3f(-0.18f, 0, -1), new Vector3f(0.86f, -0.66f, -0.05f));
    /** En garde: nearer to the middle, the point towards the enemy. */
    static final Grip READY = new Grip(new Vector3f(0.42f, -0.44f, -0.82f), new Vector3f(-0.12f, 0.70f, -0.70f), new Vector3f(-0.22f, 0, -1), new Vector3f(0.80f, -0.70f, -0.05f));
    /** On guard: the blade across the view as a bar, its flat to the blows; the other palm pushes against it. */
    static final Grip GUARD = new Grip(new Vector3f(0.42f, -0.50f, -0.82f), new Vector3f(-0.88f, 0.47f, 0), new Vector3f(-0.47f, -0.88f, 0), new Vector3f(0.88f, -0.74f, -0.05f));
    private static final float SIZE = 0.78f;

    Grip towards(Grip other, float amount) {
        return new Grip(new Vector3f(hand).lerp(other.hand, amount), new Vector3f(blade).lerp(other.blade, amount), new Vector3f(edge).lerp(other.edge, amount),
                new Vector3f(elbow).lerp(other.elbow, amount));
    }

    /** From the weapon, its blade along y and its edges along x, to the eyes. */
    Matrix4f place() {
        Vector3f up = new Vector3f(blade).normalize();
        Vector3f cut = new Vector3f(edge).sub(new Vector3f(up).mul(edge.dot(up))).normalize();
        Vector3f flat = new Vector3f(cut).cross(up);
        return new Matrix4f().translation(hand).rotate(new Quaternionf().setFromNormalized(new Matrix3f(cut, up, flat))).scale(SIZE);
    }
}
