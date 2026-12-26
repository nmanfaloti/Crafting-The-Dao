package net.ctd.ctdmod.client.skill;

import java.util.Arrays;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** A black pole and a torn cloth where faces pass. In blocks: its foot at the origin, y up, the front of the cloth towards z. */
public final class SoulBannerModel {
    /** Up to its point, in blocks. */
    public static final float HEIGHT = 48.8f / 16;
    private static final float PIXEL = 1 / 16f;
    private static final int POLE = 0x1C1B21;
    private static final int IRON = 0x656B6F;
    private static final int CLOTH = 0x221F30;
    private static final int HEM = 0x4E575F;
    /** Two corners in pixels, and a colour. */
    private record Box(float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
    }

    /** A side of a box. */
    private record Side(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f normal, int rgb) {
        static Stream<Side> of(Box b) {
            Vector3f wide = new Vector3f(b.x1 - b.x0, 0, 0);
            Vector3f high = new Vector3f(0, b.y1 - b.y0, 0);
            Vector3f deep = new Vector3f(0, 0, b.z1 - b.z0);
            Vector3f back = new Vector3f(deep).negate();
            return Stream.of(at(b, new Vector3f(b.x0, b.y0, b.z1), wide, high),
                    at(b, new Vector3f(b.x1, b.y0, b.z0), new Vector3f(wide).negate(), high),
                    at(b, new Vector3f(b.x1, b.y0, b.z1), back, high),
                    at(b, new Vector3f(b.x0, b.y0, b.z0), deep, high),
                    at(b, new Vector3f(b.x0, b.y1, b.z1), wide, back),
                    at(b, new Vector3f(b.x0, b.y0, b.z0), wide, deep));
        }

        private static Side at(Box box, Vector3f from, Vector3f u, Vector3f v) {
            return new Side(from, new Vector3f(from).add(u), new Vector3f(from).add(u).add(v), new Vector3f(from).add(v), new Vector3f(u).cross(v).normalize(), box.rgb);
        }
    }

    private static final Box[] WOOD = {
            new Box(-0.6f, 0, -0.6f, 0.6f, 41, 0.6f, POLE), new Box(-0.8f, 10, -0.8f, 0.8f, 11, 0.8f, IRON), new Box(-0.8f, 21, -0.8f, 0.8f, 22, 0.8f, IRON),
            new Box(-9, 36, 0.7f, 9, 37.2f, 1.9f, POLE), new Box(-9.6f, 35.7f, 0.5f, -8.6f, 37.5f, 2.1f, IRON), new Box(8.6f, 35.7f, 0.5f, 9.6f, 37.5f, 2.1f, IRON),
            new Box(-0.9f, 34.6f, -0.9f, 0.9f, 38.4f, 0.9f, IRON), new Box(-1.3f, 41, -0.9f, 1.3f, 42, 0.9f, IRON), new Box(-2, 42, -0.35f, 2, 44.4f, 0.35f, IRON),
            new Box(-1.3f, 44.4f, -0.3f, 1.3f, 46.6f, 0.3f, 0xADB6B8), new Box(-0.6f, 46.6f, -0.25f, 0.6f, 48.8f, 0.25f, 0xCED7D7)};

    private static final Side[] SIDES = Arrays.stream(WOOD).flatMap(Side::of).toArray(Side[]::new);

    private static final int COLUMNS = 32;
    private static final int ROWS = 10;
    private static final float TOP = 36.2f;
    private static final float LONG = 25;
    /** Half its width, more or less. */
    private static final float WIDE = 7.2f;
    /** Where a tear ends, how far down, and how fast it opens. */
    private static final float[][] TEARS = {{-0.375f, 0.42f, 9}, {0.5f, 0.56f, 10}, {0.125f, 0.70f, 6}};
    /** How far down the cloth goes in each column, 0 to 1. */
    private static final float[] TORN = torn();

    /** The souls of a banner that shows all its faces. */
    private static final float FULL = 32;
    /** Across, down, size and lean of each face, in the order they come. */
    private static final float[][] FACES = {{-0.34f, 0.30f, 1.15f, -0.2f}, {0.36f, 0.44f, 1, 0.25f}, {-0.10f, 0.68f, 0.9f, 0.1f}, {0.50f, 0.16f, 0.72f, -0.1f}, {-0.62f, 0.56f, 0.70f, 0.3f},
            {0.10f, 0.13f, 0.62f, 0}, {0.12f, 0.42f, 0.6f, -0.3f}, {-0.62f, 0.12f, 0.58f, 0.2f}, {0.62f, 0.70f, 0.62f, -0.2f}};
    /** Half of a face, in pixels. */
    private static final float FACE_WIDE = 4.0f;
    private static final float FACE_HIGH = 5.2f;
    private static final float SHINE = 0.72f;

    private static final int RIBBON = 8;
    private static final float RIBBON_WIDE = 0.45f;

    /** The last cloth drawn, and its instant. */
    @Nullable
    private static Vector3f[][] lastCloth;
    private static float lastTime;

    private SoulBannerModel() {
    }

    private static float[] torn() {
        float[] down = new float[COLUMNS + 1];
        for (int i = 0; i <= COLUMNS; i++) {
            float u = 2f * i / COLUMNS - 1;
            // teeth: long and short ones in turn, never the same
            down[i] = 0.97f - (i % 2 == 0 ? 0.03f : 0.16f) * (1 + Mth.sin(i * 2.4f)) - 0.06f * Math.abs(Mth.sin(u * 9));
            for (float[] tear : TEARS) {
                down[i] = Math.min(down[i], tear[1] + Math.abs(u - tear[0]) * tear[2]);
            }
        }
        return down;
    }

    /** Where the cloth is, in pixels. @param u across, -1 to 1, v down, 0 to 1 */
    private static Vector3f cloth(float u, float v, float time) {
        return new Vector3f(u * (7.6f - 0.9f * v) + v * v * Mth.sin(time * 1.3f), TOP - LONG * v,
                1.5f + (1 + 2.6f * v) * Mth.sin(v * 4.2f + time) * v + 1.1f * v * Mth.sin(u * 2.6f + time * 0.7f));
    }

    /**
     * @param souls how many it keeps
     * @param time  in seconds
     * @param shine how much its faces shine, 1 as usual
     */
    public static void draw(PoseStack stack, MultiBufferSource buffers, int light, int overlay, int souls, float time, float shine) {
        stack.pushPose();
        stack.scale(PIXEL, PIXEL, PIXEL);
        PoseStack.Pose pose = stack.last();
        Solid solid = new Solid(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SoulPaint.PICTURE)), light, overlay);
        for (Side side : SIDES) {
            solid.quad(side.a, side.b, side.c, side.d, side.normal, side.rgb);
        }
        Vector3f[][] cloth = cloth(time);
        cloth(solid, cloth);
        for (int side = -1; side <= 1; side += 2) {
            ribbon(solid, side, time);
        }
        int faces = Math.min(FACES.length, Mth.ceil(FACES.length * souls / FULL));
        if (faces > 0) {
            VertexConsumer out = buffers.getBuffer(SoulPaint.FACE);
            for (int i = 0; i < faces; i++) {
                face(pose, out, cloth, FACES[i], i, time, shine);
            }
        }
        stack.popPose();
    }

    /** Its corners at this instant, by column, from top to bottom. Kept for all that is drawn at the same one. */
    private static Vector3f[][] cloth(float time) {
        if (lastCloth == null || time != lastTime) {
            lastCloth = shape(time);
            lastTime = time;
        }
        return lastCloth;
    }

    private static Vector3f[][] shape(float time) {
        Vector3f[][] cloth = new Vector3f[COLUMNS + 1][ROWS + 1];
        for (int i = 0; i <= COLUMNS; i++) {
            for (int j = 0; j <= ROWS; j++) {
                cloth[i][j] = cloth(across(i), down(i, j), time);
            }
        }
        return cloth;
    }

    private static float across(int column) {
        return 2f * column / COLUMNS - 1;
    }

    private static float down(int column, int row) {
        return TORN[column] * row / ROWS;
    }

    private static void cloth(Solid solid, Vector3f[][] cloth) {
        for (int i = 0; i < COLUMNS; i++) {
            for (int j = 0; j < ROWS; j++) {
                solid.quad(cloth[i][j], cloth[i][j + 1], cloth[i + 1][j + 1], cloth[i + 1][j], i == 0 || i == COLUMNS - 1 ? HEM : CLOTH);
            }
        }
    }

    /** From an end of the crossbar. */
    private static void ribbon(Solid solid, int side, float time) {
        Vector3f before = null;
        for (int i = 0; i <= RIBBON; i++) {
            float down = 2f * i;
            Vector3f at = new Vector3f(side * (9.1f + 0.5f * Mth.sin(down * 0.4f + time)), 35.6f - down, 1.3f + down * 0.1f * Mth.sin(down * 0.35f + time));
            if (before != null) {
                float wide = RIBBON_WIDE * (1 - 0.6f * i / RIBBON);
                solid.quad(new Vector3f(before).sub(wide, 0, 0), new Vector3f(at).sub(wide, 0, 0), new Vector3f(at).add(wide, 0, 0), new Vector3f(before).add(wide, 0, 0), HEM);
            }
            before = at;
        }
    }

    /** It is laid on the parts of the cloth that it covers, seen from both sides, and wanders a little. */
    private static void face(PoseStack.Pose pose, VertexConsumer out, Vector3f[][] cloth, float[] face, int seed, float time, float shine) {
        float u = face[0] + 0.05f * Mth.sin(time * 0.5f + seed * 2);
        float v = face[1] + 0.02f * Mth.sin(time * 0.7f + seed);
        float cos = Mth.cos(face[3]);
        float sin = Mth.sin(face[3]);
        float alpha = SHINE * shine * (0.8f + 0.2f * Mth.sin(time * 0.9f + seed * 1.7f));
        float wide = FACE_WIDE * face[2];
        float high = FACE_HIGH * face[2];
        // only the part of the cloth around it
        float reach = (wide * Math.abs(cos) + high * Math.abs(sin)) / WIDE;
        int first = Math.max(0, Mth.floor((u - reach + 1) / 2 * COLUMNS));
        int last = Math.min(COLUMNS, Mth.ceil((u + reach + 1) / 2 * COLUMNS));
        float[][] x = new float[2][ROWS + 1];
        float[][] y = new float[2][ROWS + 1];
        for (int i = first; i <= last; i++) {
            int now = i - first & 1;
            float aside = (across(i) - u) * WIDE;
            for (int j = 0; j <= ROWS; j++) {
                float above = (v - down(i, j)) * LONG;
                x[now][j] = (aside * cos + above * sin) / wide;
                y[now][j] = (above * cos - aside * sin) / high;
            }
            for (int j = 0; i > first && j < ROWS; j++) {
                if (!isOut(x, j) && !isOut(y, j)) {
                    int before = 1 - now;
                    SoulPaint.face(pose, out, cloth[i - 1][j], x[before][j], y[before][j], SoulPaint.SOUL, alpha);
                    SoulPaint.face(pose, out, cloth[i - 1][j + 1], x[before][j + 1], y[before][j + 1], SoulPaint.SOUL, alpha);
                    SoulPaint.face(pose, out, cloth[i][j + 1], x[now][j + 1], y[now][j + 1], SoulPaint.SOUL, alpha);
                    SoulPaint.face(pose, out, cloth[i][j], x[now][j], y[now][j], SoulPaint.SOUL, alpha);
                }
            }
        }
    }

    /** Whether the four corners of a part of the cloth are beyond the same edge of a face. @param at along two columns */
    private static boolean isOut(float[][] at, int row) {
        float a = at[0][row];
        float b = at[0][row + 1];
        float c = at[1][row];
        float d = at[1][row + 1];
        return a >= 1 && b >= 1 && c >= 1 && d >= 1 || a <= -1 && b <= -1 && c <= -1 && d <= -1;
    }

    /** What has a colour and is lit by the world. */
    private record Solid(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, Vector3f way, Vector3f place) {
        Solid(PoseStack.Pose pose, VertexConsumer out, int light, int overlay) {
            this(pose, out, light, overlay, new Vector3f(), new Vector3f());
        }

        void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int rgb) {
            float ux = c.x - a.x, uy = c.y - a.y, uz = c.z - a.z;
            float vx = d.x - b.x, vy = d.y - b.y, vz = d.z - b.z;
            quad(a, b, c, d, place.set(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx).normalize(), rgb);
        }

        void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f normal, int rgb) {
            pose.transformNormal(normal.x, normal.y, normal.z, way);
            corner(a, rgb);
            corner(b, rgb);
            corner(c, rgb);
            corner(d, rgb);
        }

        /** All at once: the game has a much faster way for it. */
        private void corner(Vector3f at, int rgb) {
            pose.pose().transformPosition(at, place);
            out.addVertex(place.x, place.y, place.z, 0xFF000000 | rgb, SoulPaint.WHITE, SoulPaint.WHITE, overlay, light, way.x, way.y, way.z);
        }
    }
}
