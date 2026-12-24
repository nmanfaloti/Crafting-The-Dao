package net.ctd.ctdmod.client.vfx;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** A serpent of burning air: only the way it bends what is behind it shows, with a gleam on its rim. */
public final class HazeSerpent {
    private static final int SIDES = 18;
    /** Blocks between two rings of its body. */
    private static final float STEP = 0.16f;
    /** End of the head and of the neck, from the snout, in blocks. */
    private static final float HEAD = 0.95f;
    private static final float NECK = 1.35f;
    private static final float GIRTH = 0.36f;
    /** Its winding: how far to the sides, blocks for a turn, and turns for each tick. */
    private static final float SWAY = 0.42f;
    private static final float WAVE = 3.4f;
    private static final float PACE = 0.030f;

    private static final class Type extends RenderType {
        private static final RenderType HAZE = create("ctdmod_haze", DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL,
                VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(CTDShaders::haze))
                        .setTextureState(new EmptyTextureStateShard(() -> RenderSystem.setShaderTexture(0, SceneCopy.take()), () -> { }))
                        .setTransparencyState(NO_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false));

        private Type() {
            super("", DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private HazeSerpent() {
    }

    /**
     * @param pose   at its head, scaled: its girth is made for a scale of 1
     * @param trail  where its head was, the latest first, in the pose
     * @param length of its body, in the pose
     * @param shown  0 (nothing) to 1
     */
    public static void render(PoseStack pose, MultiBufferSource buffers, List<Vector3f> trail, float length, float age, int rgb, float shown, int seed) {
        List<Vector3f> spine = spine(trail, length, age);
        int last = spine.size() - 1;
        if (last < 3) {
            return;
        }
        float whole = last * STEP;
        float grown = Mth.lerp(smooth(whole / (length * 0.7f)), 0.25f, 1);              // thin while it comes out
        Matrix4f place = pose.last().pose();
        int color = Math.clamp(Math.round(shown * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
        Vector3f[] before = null;
        Vector3f[] normalsBefore = null;
        for (int i = 0; i <= last; i++) {
            float at = i * STEP;
            Vector3f way = spine.get(Math.max(i - 1, 0)).sub(spine.get(Math.min(i + 1, last)), new Vector3f()).normalize();
            Vector3f side = side(way);
            Vector3f up = side.cross(way, new Vector3f());
            float wide = width(at, whole) * grown;
            float high = wide * (at < HEAD ? 0.62f : 0.88f);
            Vector3f[] ring = new Vector3f[SIDES + 1];
            Vector3f[] normals = new Vector3f[SIDES + 1];
            for (int j = 0; j <= SIDES; j++) {
                float angle = Mth.TWO_PI * j / SIDES;
                float c = Mth.cos(angle);
                float s = Mth.sin(angle);
                ring[j] = new Vector3f(spine.get(i)).add(side.mul(c * wide, new Vector3f())).add(up.mul(s * high, new Vector3f()));
                normals[j] = side.mul(c, new Vector3f()).add(up.mul(s, new Vector3f()));
            }
            if (i > 0) {
                VertexConsumer out = buffers.getBuffer(Type.HAZE);
                for (int j = 0; j < SIDES; j++) {
                    vertex(out, pose, place, before[j], normalsBefore[j], j, at - STEP, color);
                    vertex(out, pose, place, before[j + 1], normalsBefore[j + 1], j + 1, at - STEP, color);
                    vertex(out, pose, place, ring[j + 1], normals[j + 1], j + 1, at, color);
                    vertex(out, pose, place, ring[j], normals[j], j, at, color);
                }
            }
            before = ring;
            normalsBefore = normals;
        }
        eyes(pose, buffers, spine, rgb, shown, grown, seed);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, Matrix4f place, Vector3f at, Vector3f normal, int side, float along, int color) {
        out.addVertex(place, at.x, at.y, at.z).setUv((float) side / SIDES, along).setColor(color).setNormal(pose.last(), normal.x, normal.y, normal.z);
    }

    private static void eyes(PoseStack pose, MultiBufferSource buffers, List<Vector3f> spine, int rgb, float shown, float grown, int seed) {
        Vector3f way = spine.get(0).sub(spine.get(3), new Vector3f()).normalize();
        Vector3f side = side(way);
        for (int s = -1; s <= 1; s += 2) {
            Vector3f eye = new Vector3f(spine.get(3)).add(side.mul(s * 0.24f * grown, new Vector3f())).add(0, 0.13f * grown, 0);
            Aura.draw(Effect.GLOW, pose, buffers, eye.x, eye.y, eye.z, 0.13f * grown, 0.05f, 0xFFFFFF, shown, seed);
            Aura.draw(Effect.GLOW, pose, buffers, eye.x, eye.y, eye.z, 0.28f * grown, 0.05f, rgb, shown * 0.4f, seed);
        }
    }

    private static Vector3f side(Vector3f way) {
        Vector3f side = way.cross(0, 1, 0, new Vector3f());
        return side.lengthSquared() < 1e-6f ? side.set(1, 0, 0) : side.normalize();
    }

    /** Half its width at this distance from the snout: a viper's head, a neck, and a body that thins out. */
    private static float width(float at, float whole) {
        float body = GIRTH * Mth.sqrt(Math.max(0, 1 - at / whole)) * Mth.lerp(smooth(at / (whole * 0.45f)), 0.62f, 1);
        if (at > NECK) {
            return body;
        }
        float k = at / HEAD;
        float head = k < 1 ? 0.10f + 0.27f * Mth.sin(Mth.HALF_PI * Math.min(1, k * 1.5f)) - 0.13f * smooth((k - 0.7f) / 0.3f) : 0.24f;
        return Mth.lerp(smooth((at - HEAD) / (NECK - HEAD)), head * (at < STEP / 2 ? 0.4f : 1), body);
    }

    private static float smooth(float k) {
        float c = Mth.clamp(k, 0, 1);
        return c * c * (3 - 2 * c);
    }

    /** Points at equal distances along the trail, winding to the sides behind the head. */
    private static List<Vector3f> spine(List<Vector3f> trail, float length, float age) {
        List<Vector3f> spine = new ArrayList<>();
        float next = 0;
        float done = 0;
        for (int i = 0; i + 1 < trail.size() && next <= length; i++) {
            Vector3f a = trail.get(i);
            Vector3f b = trail.get(i + 1);
            float gap = a.distance(b);
            Vector3f before = trail.get(Math.max(i - 1, 0));
            Vector3f after = trail.get(Math.min(i + 2, trail.size() - 1));
            while (gap > 1e-4f && next <= done + gap && next <= length) {
                float t = (next - done) / gap;
                Vector3f point = new Vector3f(Mth.catmullrom(t, before.x, a.x, b.x, after.x), Mth.catmullrom(t, before.y, a.y, b.y, after.y),
                        Mth.catmullrom(t, before.z, a.z, b.z, after.z));
                Vector3f side = side(a.sub(b, new Vector3f()).normalize());
                spine.add(point.add(side.mul(SWAY * smooth(next / 2.5f) * Mth.sin(Mth.TWO_PI * (next / WAVE - age * PACE)))));
                next += STEP;
            }
            done += gap;
        }
        return spine;
    }
}
