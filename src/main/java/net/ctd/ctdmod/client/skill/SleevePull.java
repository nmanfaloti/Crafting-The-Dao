package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Draws a body that is drawn along a way, head first. It stretches, and gets thinner towards the end. */
final class SleevePull {
    /** Each face is cut in this many, along and across, so that it bends. */
    private static final int CUTS = 4;
    private static final int CORNERS = 4;
    /** How far behind the head the feet are, as a share of the way. */
    private static final float LAGS = 0.75f;
    /** Share of the way after which they get thin. */
    private static final float NARROWS = 0.55f;
    private static final float THINNEST = 0.10f;

    private final Vector3f from;
    private final Vector3f over;
    private final Vector3f to;
    private final Vector3f feet;
    private final float tall;
    private final float gone;

    /**
     * @param feet where it stood, seen from the camera
     * @param to   where it goes
     * @param gone how far it is, 0 to 1
     */
    SleevePull(Vector3f feet, Vector3f to, float tall, float gone) {
        this.feet = feet;
        this.to = to;
        this.tall = tall;
        this.gone = gone;
        from = new Vector3f(feet).add(0, 0.25f * tall, 0);
        over = new Vector3f(from).lerp(to, 0.5f).add(0, 0.12f * tall, 0);
    }

    void draw(Likeness likeness, MultiBufferSource buffers, int light) {
        likeness.draw(new PoseStack().last(), type -> type.mode() == VertexFormat.Mode.QUADS && type != RenderType.lines() ? new Bent(buffers.getBuffer(type)) : TargetOutline.NOTHING, light);
    }

    private Vector3f way(float u) {
        return new Vector3f(from).mul((1 - u) * (1 - u)).fma(2 * u * (1 - u), over).fma(u * u, to);
    }

    /** Where a place of the body is now. */
    private Vector3f bend(float x, float y, float z) {
        float up = Mth.clamp(y / tall, 0, 1);
        float u = Mth.clamp(gone * (1 + LAGS) - LAGS * (1 - up), 0, 1);
        Vector3f ahead = way(Math.min(1, u + 0.04f)).sub(way(Math.max(0, u - 0.04f))).normalize();
        Vector3f side = new Vector3f(ahead).cross(0, 1, 0).normalize();
        Vector3f above = new Vector3f(side).cross(ahead);
        Vector3f level = new Vector3f(ahead.x, 0, ahead.z).normalize();
        float thin = Mth.lerp(Veil.smooth(NARROWS, 1, u), 1 - 0.35f * up * gone, THINNEST);
        // what was before them is now under them
        Vector3f bent = way(u).fma((x * side.x + z * side.z) * thin, side).fma(-(x * level.x + z * level.z) * thin, above);
        return new Vector3f(feet).add(x, y, z).lerp(bent, Veil.smooth(0, 0.30f, gone));
    }

    /** Takes the corners of a face, and gives many small ones. */
    private final class Bent implements VertexConsumer {
        private final VertexConsumer out;
        private final float[][] places = new float[CORNERS][3];
        private final float[][] uvs = new float[CORNERS][2];
        private final int[] colors = new int[CORNERS];
        private final int[] lights = new int[CORNERS];
        private int count;

        private Bent(VertexConsumer out) {
            this.out = out;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            places[count] = new float[] {x, y, z};
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            colors[count] = alpha << 24 | red << 16 | green << 8 | blue;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            uvs[count] = new float[] {u, v};
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            lights[count] = v << 16 | u;
            return this;
        }

        /** The last thing that is told of a corner. */
        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (++count == CORNERS) {
                count = 0;
                cut();
            }
            return this;
        }

        private float mix(float a, float b, float c, float d, float s, float t) {
            return Mth.lerp(t, Mth.lerp(s, a, b), Mth.lerp(s, d, c));
        }

        private void cut() {
            Vector3f[][] points = new Vector3f[CUTS + 1][CUTS + 1];
            for (int j = 0; j <= CUTS; j++) {
                for (int i = 0; i <= CUTS; i++) {
                    float[] p = new float[3];
                    for (int axis = 0; axis < 3; axis++) {
                        p[axis] = mix(places[0][axis], places[1][axis], places[2][axis], places[3][axis], (float) i / CUTS, (float) j / CUTS);
                    }
                    points[j][i] = bend(p[0], p[1], p[2]);
                }
            }
            for (int j = 0; j < CUTS; j++) {
                for (int i = 0; i < CUTS; i++) {
                    Vector3f normal = new Vector3f(points[j][i + 1]).sub(points[j][i]).cross(new Vector3f(points[j + 1][i]).sub(points[j][i]));
                    if (normal.lengthSquared() < 1e-14f) {
                        continue;
                    }
                    normal.normalize();
                    for (int c = 0; c < CORNERS; c++) {
                        int row = c < 2 ? j : j + 1;
                        int column = c == 1 || c == 2 ? i + 1 : i;
                        float s = (float) column / CUTS;
                        float t = (float) row / CUTS;
                        Vector3f p = points[row][column];
                        out.addVertex(p.x, p.y, p.z).setColor(colors[0]).setUv(mix(uvs[0][0], uvs[1][0], uvs[2][0], uvs[3][0], s, t), mix(uvs[0][1], uvs[1][1], uvs[2][1], uvs[3][1], s, t))
                                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(lights[0]).setNormal(normal.x, normal.y, normal.z);
                    }
                }
            }
        }
    }
}
