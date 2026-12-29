package net.ctd.ctdmod.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Relief;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Lines of light on the ground that say where a blow will fall, around the place the pose is at. Angles are in radians. */
public record GroundMarks(PoseStack pose, FxBrush brush, Relief relief, int rgb, int seed) {
    public static final float LIFT = 0.08f;
    /** How much wider than a line its shade is. */
    private static final float ROOM = 0.14f;
    /** Pieces of a circle of light. */
    private static final int PIECES = 12;

    public void ring(float radius, float strength) {
        arc(0, Mth.TWO_PI, radius, 0.10f, strength);
    }

    /** A band of light that follows the ground, {@code width} on each side. */
    public void arc(float from, float to, float radius, float width, float strength) {
        if (radius > width && strength > 0.01f) {
            float piece = (to - from) / PIECES;
            boolean closed = to - from >= Mth.TWO_PI;
            for (int i = 0; i < PIECES; i++) {                                              // a beam dies at its end: each runs under the next
                float start = from + piece * i;
                float length = closed || i < PIECES - 1 ? 2 * piece : piece;
                Aura.sheet(Effect.SHADE, pose, brush.buffers(), 2, 6, (u, v, out) ->
                        shade(start + piece * (v * 0.5f + 0.5f), radius + u * (width * 1.2f + ROOM), out, strength), rgb, seed);
                Aura.sheet(Effect.BEAM, pose, brush.buffers(), 2, 6, (u, v, out) ->
                        onGround(start + length * (v * 0.5f + 0.5f), radius + u * width * 2, out, strength * 0.7f), rgb, seed);
            }
        }
    }

    /** The same, straight away from the centre. */
    public void line(float angle, float length, float width, float strength) {
        beside(angle, 0, length, width, strength);
    }

    /** The same, {@code apart} blocks aside from the centre. */
    public void beside(float angle, float apart, float length, float width, float strength) {
        for (Effect effect : new Effect[] {Effect.SHADE, Effect.BEAM}) {
            Aura.sheet(effect, pose, brush.buffers(), 2, 16, (u, v, out) -> {
                float far = 0.8f + (length - 0.8f) * (v * 0.5f + 0.5f);
                float aside = apart + u * (effect == Effect.BEAM ? width * 2 : width * 1.2f + ROOM);
                float x = Mth.cos(angle) * far - Mth.sin(angle) * aside;
                float z = Mth.sin(angle) * far + Mth.cos(angle) * aside;
                float turn = (float) Math.atan2(z, x);
                float reach = Mth.sqrt(x * x + z * z);
                return effect == Effect.BEAM ? onGround(turn, reach, out, strength) : shade(turn, reach, out, strength);
            }, rgb, seed);
        }
    }

    /** Light is not seen on snow: something dark goes under it there. */
    private float shade(float angle, float far, Vector3f out, float strength) {
        float seen = onGround(angle, far, out, Math.min(1, 1.3f * strength)) * relief.pale(angle, far);
        out.y -= LIFT / 3;
        return seen;
    }

    public float onGround(float angle, float far, Vector3f out, float strength) {
        out.set(Mth.cos(angle) * far, relief.height(angle, far) + LIFT, Mth.sin(angle) * far);
        return strength * relief.open(angle, far);
    }
}
