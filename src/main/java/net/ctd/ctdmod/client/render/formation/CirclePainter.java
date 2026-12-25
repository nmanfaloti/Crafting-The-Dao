package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * Draws the shapes a {@link FormationCircle} is made of, in light. Turning shapes make a full turn in the given
 * ticks, clockwise if positive and the other way if negative.
 *
 * @param ready from 0 to 1, whether the effect of the formation has all it needs
 */
record CirclePainter(PoseStack poseStack, MultiBufferSource buffers, long time, float partialTick, float ready) {
    /** Height of the light rising around a circle. */
    static final float LIGHT_HEIGHT = 1.1f;
    /** Rows of a picture of lines. */
    static final int LINE_ROWS = 4;

    /** Width of the picture of a line, with its halo. */
    private static final float LINE_WIDTH = 0.7f;
    private static final int LIGHT_SEGMENTS = 64;
    private static final int RING_SEGMENTS = 96;

    /** One end of a line, which stops at some distance from it. */
    record End(float distance, float turn, float gap) {
        /** The end at a position on the ground, from the centre. */
        static End at(float x, float z, float gap) {
            return new End(Mth.sqrt(x * x + z * z), (float) Mth.atan2(z, x) / Mth.TWO_PI, gap);
        }
    }

    static RenderType glow(String name) {
        return FormationRenderTypes.glow(FormationVertices.texture("entity/formation/" + name));
    }

    /** Progress, from 0 to 1, of a part that appears between two moments of the activation. */
    static float part(float activation, float from, float to) {
        return Mth.clamp((activation - from) / (to - from), 0, 1);
    }

    static float x(float distance, float turn) {
        return distance * Mth.cos(turn * Mth.TWO_PI);
    }

    static float z(float distance, float turn) {
        return distance * Mth.sin(turn * Mth.TWO_PI);
    }

    private float turn(int ticks) {
        return Math.signum(ticks) * (time % Math.abs(ticks) + partialTick) / Math.abs(ticks);
    }

    /**
     * Draws a line growing from one end to the other.
     *
     * @param lines a picture with {@link #LINE_ROWS} kinds of lines
     * @param row   the kind of line
     */
    void line(RenderType lines, int row, End from, End to, float progress) {
        // Half a pixel inside its row, to not catch the colour of the next one
        strip(lines, from, to, progress, LINE_WIDTH, 0, 1, (row + 1 / 128f) / LINE_ROWS,
                (row + 127 / 128f) / LINE_ROWS);
    }

    /** Draws a round line around the centre, growing clockwise from the east. */
    void ring(RenderType lines, int row, float distance, float progress) {
        for (int i = 0; i < RING_SEGMENTS && i < progress * RING_SEGMENTS; i++) {
            line(lines, row, new End(distance, (float) i / RING_SEGMENTS, 0),
                    new End(distance, (float) (i + 1) / RING_SEGMENTS, 0), Math.min(1, progress * RING_SEGMENTS - i));
        }
    }

    /** Draws a flat straight strip, showing the given part of its picture. The top of the picture is on the left. */
    void strip(RenderType type, End from, End to, float progress, float width, float u0, float u1, float v0,
            float v1) {
        float startX = x(from.distance, from.turn);
        float startZ = z(from.distance, from.turn);
        float wayX = x(to.distance, to.turn) - startX;
        float wayZ = z(to.distance, to.turn) - startZ;
        float length = Mth.sqrt(wayX * wayX + wayZ * wayZ);
        float start = from.gap / length;
        float end = Mth.lerp(progress, start, 1 - to.gap / length);
        if (progress <= 0 || end <= start) {
            return;
        }
        float sideX = wayZ / length * width / 2;
        float sideZ = -wayX / length * width / 2;
        float u = Mth.lerp(progress, u0, u1);
        VertexConsumer buffer = buffers.getBuffer(type);
        point(buffer, startX + wayX * start + sideX, 0, startZ + wayZ * start + sideZ, u0, v0, 1);
        point(buffer, startX + wayX * start - sideX, 0, startZ + wayZ * start - sideZ, u0, v1, 1);
        point(buffer, startX + wayX * end - sideX, 0, startZ + wayZ * end - sideZ, u, v1, 1);
        point(buffer, startX + wayX * end + sideX, 0, startZ + wayZ * end + sideZ, u, v0, 1);
    }

    /**
     * Draws a square picture lying flat at a position, its top to the north.
     *
     * @param size  length of its sides
     * @param index which part to show, of a picture with {@code count} parts side by side
     */
    void tile(RenderType type, float x, float z, float size, int index, int count, float alpha) {
        if (alpha <= 0) {
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(type);
        float half = size / 2;
        float u0 = (float) index / count;
        float u1 = (float) (index + 1) / count;
        point(buffer, x - half, 0, z - half, u0, 0, alpha);
        point(buffer, x - half, 0, z + half, u0, 1, alpha);
        point(buffer, x + half, 0, z + half, u1, 1, alpha);
        point(buffer, x + half, 0, z - half, u1, 0, alpha);
    }

    /** Draws a round picture around the centre, growing while it appears. */
    void picture(RenderType type, float radius, int turnTicks, float progress) {
        turnedPicture(type, radius, turn(turnTicks), progress);
    }

    /** The same, at this share of its turn. */
    void turnedPicture(RenderType type, float radius, float turn, float progress) {
        if (progress <= 0) {
            return;
        }
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(-turn * Mth.TWO_PI));
        FormationVertices.addDisc(buffers.getBuffer(type), poseStack.last(), radius * Mth.lerp(progress, 0.5f, 1), 1,
                progress, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }

    /** Draws a wall of light rising around the circle. */
    void light(RenderType type, float distance, int turnTicks, float progress) {
        if (progress <= 0) {
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(type);
        float turn = turn(turnTicks);
        for (int i = 0; i < LIGHT_SEGMENTS; i++) {
            float from = (float) i / LIGHT_SEGMENTS;
            float to = (float) (i + 1) / LIGHT_SEGMENTS;
            lightPoint(buffer, distance, from, turn, 0, progress);
            lightPoint(buffer, distance, to, turn, 0, progress);
            lightPoint(buffer, distance, to, turn, LIGHT_HEIGHT * progress, progress);
            lightPoint(buffer, distance, from, turn, LIGHT_HEIGHT * progress, progress);
        }
    }

    /** Draws walls of light rising around a square, moving along it. */
    void squareLight(RenderType type, float distance, int turnTicks, float progress) {
        if (progress <= 0) {
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(type);
        float height = LIGHT_HEIGHT * progress;
        for (int side = 0; side < 4; side++) {
            // From a corner of the square to the next one
            float x = side == 0 || side == 3 ? -distance : distance;
            float z = side < 2 ? -distance : distance;
            float nextX = side < 2 ? distance : -distance;
            float nextZ = side == 1 || side == 2 ? distance : -distance;
            float u = turn(turnTicks) + side / 4f;
            point(buffer, x, 0, z, u, 1, progress);
            point(buffer, nextX, 0, nextZ, u + 0.25f, 1, progress);
            point(buffer, nextX, height, nextZ, u + 0.25f, 0, progress);
            point(buffer, x, height, z, u, 0, progress);
        }
    }

    private void lightPoint(VertexConsumer buffer, float distance, float around, float turn, float y, float alpha) {
        point(buffer, x(distance, around + turn), y, z(distance, around + turn), around, y == 0 ? 1 : 0, alpha);
    }

    /** Adds a point of a shape of light. */
    void point(VertexConsumer buffer, float x, float y, float z, float u, float v, float alpha) {
        FormationVertices.add(buffer, poseStack.last(), x, y, z, u, v, 1, alpha, LightTexture.FULL_BRIGHT);
    }

    /** Adds a point of a shape of light, in a colour that multiplies its picture. */
    void point(VertexConsumer buffer, float x, float y, float z, float u, float v, int color, float alpha) {
        FormationVertices.addColored(buffer, poseStack.last(), x, y, z, u, v,
                FastColor.ARGB32.color(FastColor.as8BitChannel(alpha), color), LightTexture.FULL_BRIGHT);
    }
}
