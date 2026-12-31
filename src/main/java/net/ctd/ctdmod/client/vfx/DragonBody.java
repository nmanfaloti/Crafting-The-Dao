package net.ctd.ctdmod.client.vfx;

import java.util.function.Function;

import it.unimi.dsi.fastutil.floats.FloatUnaryOperator;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Spirit.Matter;
import net.ctd.ctdmod.client.vfx.Spirit.Shape;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** A dragon of lightning whose body follows a path. */
public final class DragonBody {
    /** Places of its body where the path is worked out; the points of the model lie between them. */
    private static final int KNOTS = 48;
    /** From its snout to the origin of the model, in the model. */
    private static final float SNOUT = 1.8f;
    private static final float EYE_AHEAD = 0.55f;
    private static final float EYE_ASIDE = 0.27f;
    private static final float EYE_UP = 0.32f;

    private DragonBody() {
    }

    /**
     * @param path  place of the snout and of what follows: from the distance behind the snout, in blocks
     * @param side  a direction across the path, never along it; null for one that never goes straight up or down
     * @param scale of the model
     * @param far   whether it is seen from afar
     */
    public static void render(PoseStack pose, MultiBufferSource buffers, Function<Float, Vector3f> path, @Nullable Vector3f side, float scale, boolean far,
            int rgb, float shown, int seed) {
        render(pose, buffers, path, side, scale, behind -> 1, far, Matter.LIGHTNING, rgb, rgb, shown, seed);
    }

    /**
     * One of any matter, whose thickness changes along its body.
     *
     * @param thick share of its thickness that is left, from the distance behind the snout, in blocks: 0 where there is nothing of it yet
     * @param glow  colour of the light around it
     */
    public static void render(PoseStack pose, MultiBufferSource buffers, Function<Float, Vector3f> path, @Nullable Vector3f side, float scale, FloatUnaryOperator thick,
            boolean far, Matter matter, int rgb, int glow, float shown, int seed) {
        float whole = SNOUT + Spirit.DRAGON_LENGTH;
        Vector3f[] places = new Vector3f[KNOTS + 1];
        float[] left = new float[KNOTS + 1];
        for (int i = 0; i <= KNOTS; i++) {
            places[i] = path.apply(whole * i / KNOTS * scale);
            left[i] = thick.apply(whole * i / KNOTS * scale);
        }
        Vector3f[] ways = new Vector3f[KNOTS + 1];
        Vector3f[] sides = new Vector3f[KNOTS + 1];
        Vector3f[] ups = new Vector3f[KNOTS + 1];
        for (int i = 0; i <= KNOTS; i++) {
            ways[i] = places[Math.max(i - 1, 0)].sub(places[Math.min(i + 1, KNOTS)], new Vector3f());
            ways[i] = ways[i].lengthSquared() < 1e-8f ? new Vector3f(0, -1, 0) : ways[i].normalize();
            Vector3f level = side != null ? side : ways[i].cross(0, 1, 0, new Vector3f());
            ups[i] = level.cross(ways[i], new Vector3f()).normalize();
            sides[i] = ways[i].cross(ups[i], new Vector3f());
        }
        Vector3f up = new Vector3f();                          // used again for each of its thousands of points
        Vector3f across = new Vector3f();
        Spirit.Bend bend = (point, normal) -> {
            float at = Mth.clamp((SNOUT - point.x) / whole, 0, 0.9999f) * KNOTS;
            int i = (int) at;
            float t = at - i;
            float own = scale * Mth.lerp(t, left[i], left[i + 1]);
            float y = point.y * own;
            float z = point.z * own;
            point.set(places[i]).lerp(places[i + 1], t);
            up.set(ups[i]).lerp(ups[i + 1], t);
            across.set(sides[i]).lerp(sides[i + 1], t);
            point.add(up.x * y + across.x * z, up.y * y + across.y * z, up.z * y + across.z * z);
            Vector3f way = ways[i];
            normal.set(way.x * normal.x + up.x * normal.y + across.x * normal.z, way.y * normal.x + up.y * normal.y + across.y * normal.z,
                    way.z * normal.x + up.z * normal.y + across.z * normal.z);
        };
        Spirit.render(Shape.DRAGON, far, matter, pose, buffers, rgb, shown, bend);
        Vector3f none = new Vector3f(0, 1, 0);
        for (int s = -1; s <= 1; s += 2) {
            Vector3f eye = new Vector3f(EYE_AHEAD, EYE_UP, s * EYE_ASIDE);
            bend.apply(eye, none);
            Aura.draw(Effect.GLOW, pose, buffers, eye.x, eye.y, eye.z, 0.30f * scale, 0.1f, 0xFFFFFF, shown, seed);
        }
        for (int i = 0; i < KNOTS; i += 8) {                                                     // the light around it
            Aura.draw(i % 16 == 0 ? Effect.THREADS : Effect.GLOW, pose, buffers, places[i].x, places[i].y, places[i].z, 1.5f * scale * left[i], 0, glow, 0.45f * shown, seed + i);
        }
    }
}
