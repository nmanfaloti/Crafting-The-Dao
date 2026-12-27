package net.ctd.ctdmod.client.vfx;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Spirit.Matter;
import net.ctd.ctdmod.client.vfx.Spirit.Shape;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** A tiger of Qi that gallops and leaps. Its model stands on the origin and looks along X; it is moved here, joint by joint. */
public final class TigerBody {
    /** Height of its shoulders, and how far ahead of the origin its jaws are, in the model. */
    public static final float HIGH = 1.2f;
    public static final float JAWS = 1.5f;

    /** One pair of legs, from its root to its paw. The heights over which a joint bends are around it. */
    private enum Legs {
        FORE(0.47f, 0.86f, 0.42f, 0.52f, 0.48f, 0.24f), HIND(-0.70f, 0.82f, -0.60f, 0.50f, -0.82f, 0.29f);

        private final float rootX;
        private final float rootY;
        private final float kneeX;
        private final float kneeY;
        private final float ankleX;
        private final float ankleY;

        Legs(float rootX, float rootY, float kneeX, float kneeY, float ankleX, float ankleY) {
            this.rootX = rootX;
            this.rootY = rootY;
            this.kneeX = kneeX;
            this.kneeY = kneeY;
            this.ankleX = ankleX;
            this.ankleY = ankleY;
        }
    }

    /** How far each joint of a leg turns, forward when positive. */
    private record Step(float root, float knee, float ankle) {
        private Step mix(Step other, float k) {
            return new Step(Mth.lerp(k, root, other.root), Mth.lerp(k, knee, other.knee), Mth.lerp(k, ankle, other.ankle));
        }
    }

    /**
     * What it is doing.
     *
     * @param stride where it is in its gallop: one round is one bound
     * @param leap   0 as it runs, 1 stretched out in the air, its fore paws at its prey
     * @param crouch 0 to 1, before it starts
     */
    public record Gait(float stride, float leap, float crouch) {
    }

    private static final Step REACHES = new Step(1.15f, 0.35f, -0.55f);
    private static final Step KICKS = new Step(-1.05f, -0.25f, -0.45f);
    private static final Step FORE_CROUCHES = new Step(0.75f, -1.15f, 0.35f);
    private static final Step HIND_CROUCHES = new Step(0.70f, -1.30f, 0.75f);

    private static final float EYE_AHEAD = 1.36f;
    private static final float EYE_UP = 1.27f;
    private static final float EYE_ASIDE = 0.13f;

    private TigerBody() {
    }

    /** @param pose already on the ground under it, X ahead, one block for one of the model */
    public static void render(PoseStack pose, MultiBufferSource buffers, Gait gait, boolean far, int rgb, int eyes, float shown, int seed) {
        float round = gait.stride * Mth.TWO_PI;
        float runs = (1 - gait.leap) * (1 - gait.crouch);
        // its spine closes when its paws meet under it, and opens as it flies
        float arch = 0.36f * Mth.sin(round) * runs - 0.10f * gait.leap + 0.10f * gait.crouch;
        float rise = (0.10f + 0.10f * Mth.cos(round)) * runs - 0.30f * gait.crouch;
        float pitch = 0.13f * Mth.cos(round + 0.6f) * runs + 0.10f * gait.leap - 0.06f * gait.crouch;
        Step[] steps = new Step[4];                                  // fore left, fore right, hind left, hind right
        for (int side = 0; side < 2; side++) {
            float later = side * 0.55f;
            steps[side] = gallop(round + 0.4f + later, 1).mix(REACHES, gait.leap).mix(FORE_CROUCHES, gait.crouch);
            steps[2 + side] = gallop(round + Mth.PI + 0.4f + later, -1).mix(KICKS, gait.leap).mix(HIND_CROUCHES, gait.crouch);
        }
        float wave = round + seed;
        float cos = Mth.cos(pitch);
        float sin = Mth.sin(pitch);
        Spirit.Bend bend = (point, normal) -> {
            if (point.x > -1.12f && point.x < 0.95f) {
                Legs legs = point.x > -0.12f ? Legs.FORE : Legs.HIND;
                float loose = smooth(legs.rootY + 0.10f, legs.rootY - 0.22f, point.y) * smooth(0.04f, 0.14f, Math.abs(point.z));
                if (loose > 0) {
                    walk(point, normal, legs, steps[(legs == Legs.FORE ? 0 : 2) + (point.z > 0 ? 1 : 0)], loose);
                }
            }
            // the back bends like a bow: down at both ends when it closes
            float off = Mth.clamp(point.x, -1.1f, 1.0f);
            float lean = -arch * off;
            point.y += -0.5f * arch * off * off + (point.x - off) * lean;
            turn(normal, lean);
            if (point.x < -0.95f) {                                  // the tail follows as a whip
                float out = -0.95f - point.x;
                point.y += out * (0.28f * Mth.sin(wave - out * 2.6f) + 0.18f * gait.leap);
                point.z += out * 0.22f * Mth.sin(0.5f * wave - out * 1.9f);
            }
            if (point.x > 0.75f) {                                   // the head keeps looking at its prey
                float up = smooth(0.75f, 1.10f, point.x) * (0.5f * arch - 0.6f * pitch);
                spin(point, normal, 0.80f, 1.08f, up);
            }
            float x = point.x;
            float y = point.y - 0.9f;
            point.x = x * cos - y * sin;
            point.y = Math.max(0.01f, x * sin + y * cos + 0.9f + rise);
            float nx = normal.x;
            normal.x = nx * cos - normal.y * sin;
            normal.y = nx * sin + normal.y * cos;
        };
        Spirit.render(Shape.TIGER, far, Matter.FUR, pose, buffers, rgb, shown, bend);
        Vector3f none = new Vector3f(0, 1, 0);
        for (int s = -1; s <= 1; s += 2) {
            Vector3f eye = new Vector3f(EYE_AHEAD, EYE_UP, s * EYE_ASIDE);
            bend.apply(eye, none);
            Aura.draw(Effect.GLOW, pose, buffers, eye.x, eye.y, eye.z, 0.17f, 0.05f, eyes, shown, seed);
        }
        for (int i = 0; i < 3; i++) {                                // the heat around it
            Vector3f heart = new Vector3f(0.7f - 0.75f * i, 0.95f, 0);
            bend.apply(heart, none);
            Aura.draw(Effect.GLOW, pose, buffers, heart.x, heart.y, heart.z, 1.0f, 0, rgb, 0.30f * shown, seed + i);
        }
    }

    /** A leg swings ahead while it is folded, and comes back straight. @param folds the way its knee bends */
    private static Step gallop(float round, int folds) {
        float swing = Mth.sin(round);
        float lifted = Math.max(0, Mth.cos(round));
        return new Step(0.10f + 0.95f * swing, (folds > 0 ? -1.25f : -0.95f) * lifted + 0.15f * swing, (folds > 0 ? -0.55f : 0.75f) * lifted - 0.35f * Math.max(0, -swing));
    }

    /** From the paw up: each joint carries all that is under it. */
    private static void walk(Vector3f point, Vector3f normal, Legs legs, Step step, float loose) {
        float y = point.y;
        spin(point, normal, legs.ankleX, legs.ankleY, step.ankle * smooth(legs.ankleY + 0.08f, legs.ankleY - 0.08f, y));
        spin(point, normal, legs.kneeX, legs.kneeY, step.knee * smooth(legs.kneeY + 0.12f, legs.kneeY - 0.12f, y));
        spin(point, normal, legs.rootX, legs.rootY, step.root * loose);
    }

    private static void spin(Vector3f point, Vector3f normal, float x, float y, float angle) {
        if (angle == 0) {
            return;
        }
        float cos = Mth.cos(angle);
        float sin = Mth.sin(angle);
        float dx = point.x - x;
        float dy = point.y - y;
        point.x = x + dx * cos - dy * sin;
        point.y = y + dx * sin + dy * cos;
        float nx = normal.x;
        normal.x = nx * cos - normal.y * sin;
        normal.y = nx * sin + normal.y * cos;
    }

    private static void turn(Vector3f normal, float slope) {
        normal.x -= slope * normal.y;
    }

    /** 0 at from, 1 at to, whichever is the greater. */
    private static float smooth(float from, float to, float at) {
        float k = Mth.clamp((at - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }
}
