package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import javax.annotation.Nullable;
import net.ctd.ctdmod.formation.ZoneForm;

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
 * @param countdown of a formation that does not last: its edge shows it
 */
record CirclePainter(PoseStack poseStack, MultiBufferSource buffers, long time, float partialTick, float ready,
        float limit, @Nullable Countdown countdown) {
    /** Height of the light rising around a circle. */
    static final float LIGHT_HEIGHT = 1.1f;
    /** Rows of a picture of lines. */
    static final int LINE_ROWS = 4;

    /** Width of the picture of a line, with its halo. */
    private static final float LINE_WIDTH = 0.7f;
    /** The same for the edge of the zone, which is thinner than the circle. */
    static final float LIMIT_WIDTH = 0.35f;
    private static final int LIGHT_SEGMENTS = 64;
    private static final int RING_SEGMENTS = 96;
    /** Parts of a segment that go out one after the other. */
    private static final int COUNTDOWN_PARTS = 4;
    /** Its edge is easier to see: it is read in a fight. */
    private static final float COUNTDOWN_WIDTH = 0.5f;
    /** Length of the end that burns, in turns. */
    private static final float HEAD = 0.012f;
    /** The way from the centre to the ends of the segments of a ring, and to their middles. */
    private static final float[] RING_X = new float[RING_SEGMENTS + 1];
    private static final float[] RING_Z = new float[RING_SEGMENTS + 1];
    private static final float[] RING_MIDDLE_X = new float[RING_SEGMENTS];
    private static final float[] RING_MIDDLE_Z = new float[RING_SEGMENTS];

    static {
        for (int i = 0; i <= RING_SEGMENTS; i++) {
            RING_X[i] = x(1, (float) i / RING_SEGMENTS);
            RING_Z[i] = z(1, (float) i / RING_SEGMENTS);
        }
        for (int i = 0; i < RING_SEGMENTS; i++) {
            RING_MIDDLE_X[i] = x(1, (i + 0.5f) / RING_SEGMENTS);
            RING_MIDDLE_Z[i] = z(1, (i + 0.5f) / RING_SEGMENTS);
        }
    }

    /**
     * A kind of line.
     *
     * @param lines a picture with {@link #LINE_ROWS} of them
     */
    record Line(RenderType lines, int row) {
    }

    /** One end of a line, which stops at some distance from it. */
    record End(float distance, float turn, float gap) {
        /** The end at a position on the ground, from the centre. */
        static End at(float x, float z, float gap) {
            return new End(Mth.sqrt(x * x + z * z), (float) Mth.atan2(z, x) / Mth.TWO_PI, gap);
        }
    }

    /** A round place, from the centre, where the edge of the zone is not drawn. */
    record Hole(float x, float z, float radius) {
        private boolean has(float atX, float atZ) {
            return Mth.square(atX - x) + Mth.square(atZ - z) < radius * radius;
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
        line(lines, row, from, to, progress, LINE_WIDTH);
    }

    private void line(RenderType lines, int row, End from, End to, float progress, float width) {
        strip(lines, from, to, progress, width, 0, 1, lineTop(row), lineBottom(row));
    }

    // Half a pixel inside its row, to not catch the colour of the next one

    private static float lineTop(int row) {
        return (row + 1 / 128f) / LINE_ROWS;
    }

    private static float lineBottom(int row) {
        return (row + 127 / 128f) / LINE_ROWS;
    }

    /** Draws a round line around the centre, growing clockwise from the east. */
    void ring(RenderType lines, int row, float distance, float progress) {
        ring(lines, row, distance, progress, LINE_WIDTH, null);
    }

    private void ring(RenderType lines, int row, float distance, float progress, float width, @Nullable Hole hole) {
        if (progress <= 0 || distance <= 0) {
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(lines);
        float v0 = lineTop(row);
        float v1 = lineBottom(row);
        for (int i = 0; i < RING_SEGMENTS && i < progress * RING_SEGMENTS; i++) {
            if (hole != null && hole.has(distance * RING_MIDDLE_X[i], distance * RING_MIDDLE_Z[i])) {
                continue;
            }
            float grown = Math.min(1, progress * RING_SEGMENTS - i);
            float startX = distance * RING_X[i];
            float startZ = distance * RING_Z[i];
            float endX = Mth.lerp(grown, startX, distance * RING_X[i + 1]);
            float endZ = Mth.lerp(grown, startZ, distance * RING_Z[i + 1]);
            float sideX = RING_MIDDLE_X[i] * width / 2;
            float sideZ = RING_MIDDLE_Z[i] * width / 2;
            point(buffer, startX + sideX, 0, startZ + sideZ, 0, v0, 1);
            point(buffer, startX - sideX, 0, startZ - sideZ, 0, v1, 1);
            point(buffer, endX - sideX, 0, endZ - sideZ, grown, v1, 1);
            point(buffer, endX + sideX, 0, endZ + sideZ, grown, v0, 1);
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

    /** The same in a colour that multiplies its picture. */
    void coloredPicture(RenderType type, float radius, int turnTicks, float progress, int color) {
        VertexConsumer buffer = buffers.getBuffer(type);
        float turn = turn(turnTicks);
        float reach = radius * Mth.lerp(progress, 0.5f, 1) * Mth.SQRT_OF_TWO;
        for (int corner = 0; corner < 4; corner++) {
            float at = turn + corner / 4f + 0.125f;
            point(buffer, x(reach, at), 0, z(reach, at), corner == 0 || corner == 3 ? 1 : 0, corner < 2 ? 1 : 0, color,
                    progress);
        }
    }

    /**
     * Draws the edge of the zone.
     *
     * @param hole where it is not drawn, if there is one
     */
    void limitLine(Line line, ZoneForm form, float progress, @Nullable Hole hole) {
        if (countdown != null) {
            countdownLine(line, form, progress, countdown);
            return;
        }
        switch (form) {
            case ROUND -> ring(line.lines, line.row, limit, progress, LIMIT_WIDTH, hole);
            case SQUARE -> {
                float corners = limit * Mth.SQRT_OF_TWO;
                for (int side = 0; side < 4; side++) {
                    limitSide(line, new End(corners, side / 4f + 0.125f, 0), new End(corners, side / 4f + 0.375f, 0),
                            progress, hole);
                }
            }
        }
    }

    /** The edge of a formation that does not last: it is drawn clockwise from the front, then goes out the same way. */
    private void countdownLine(Line line, ZoneForm form, float progress, Countdown time) {
        VertexConsumer buffer = buffers.getBuffer(line.lines);
        float v0 = lineTop(line.row);
        float v1 = lineBottom(line.row);
        for (int i = 0; i < RING_SEGMENTS * COUNTDOWN_PARTS; i++) {
            float from = (float) i / (RING_SEGMENTS * COUNTDOWN_PARTS);
            float to = (float) (i + 1) / (RING_SEGMENTS * COUNTDOWN_PARTS);
            if (time.has((from + to) / 2, progress)) {
                part(buffer, form, from, to, COUNTDOWN_WIDTH, v0, v1);
            }
        }
        if (time.left() > 0 && time.left() < 1) {
            // its end burns
            part(buffer, form, time.head(), time.head() + HEAD, COUNTDOWN_WIDTH * 2, v0, v1);
            part(buffer, form, time.head(), time.head() + HEAD / 2, COUNTDOWN_WIDTH * 3, v0, v1);
        }
    }

    /** A part of the edge between two turns. */
    private void part(VertexConsumer buffer, ZoneForm form, float from, float to, float width, float v0, float v1) {
        float in = 1 - width / 2 / limit;
        float out = 1 + width / 2 / limit;
        float start = edge(form, from);
        float end = edge(form, to);
        float startX = x(start, from), startZ = z(start, from), endX = x(end, to), endZ = z(end, to);
        point(buffer, startX * out, 0, startZ * out, 0, v0, 1);
        point(buffer, startX * in, 0, startZ * in, 0, v1, 1);
        point(buffer, endX * in, 0, endZ * in, 1, v1, 1);
        point(buffer, endX * out, 0, endZ * out, 1, v0, 1);
    }

    /** How far the edge of the zone is at this turn. */
    private float edge(ZoneForm form, float turn) {
        return switch (form) {
            case ROUND -> limit;
            case SQUARE -> limit / Math.max(Mth.abs(x(1, turn)), Mth.abs(z(1, turn)));
        };
    }

    /** One side of a square edge, cut in two by the hole if it goes through it. */
    private void limitSide(Line line, End from, End to, float progress, @Nullable Hole hole) {
        float fromX = x(from.distance, from.turn);
        float fromZ = z(from.distance, from.turn);
        float length = from.distance * Mth.SQRT_OF_TWO;
        float wayX = (x(to.distance, to.turn) - fromX) / length;
        float wayZ = (z(to.distance, to.turn) - fromZ) / length;
        float half = 0;
        float along = 0;
        if (hole != null) {
            along = (hole.x - fromX) * wayX + (hole.z - fromZ) * wayZ;
            float aside = (hole.x - fromX) * wayZ - (hole.z - fromZ) * wayX;
            half = Mth.sqrt(Math.max(0, hole.radius * hole.radius - aside * aside));
        }
        if (half == 0 || along + half <= 0 || along - half >= length) {
            line(line.lines, line.row, from, to, progress, LIMIT_WIDTH);
            return;
        }
        if (along > half) {
            line(line.lines, line.row, from, End.at(fromX + wayX * (along - half), fromZ + wayZ * (along - half), 0),
                    progress, LIMIT_WIDTH);
        }
        if (along + half < length) {
            line(line.lines, line.row, End.at(fromX + wayX * (along + half), fromZ + wayZ * (along + half), 0), to,
                    progress, LIMIT_WIDTH);
        }
    }

    /** A wall of light only where the edge still is. */
    private void countdownLight(RenderType type, ZoneForm form, int turnTicks, float progress, Countdown time) {
        VertexConsumer buffer = buffers.getBuffer(type);
        float turn = turn(turnTicks);
        float height = LIGHT_HEIGHT * progress;
        for (int i = 0; i < RING_SEGMENTS; i++) {
            float from = (float) i / RING_SEGMENTS;
            float to = (float) (i + 1) / RING_SEGMENTS;
            if (!time.has((from + to) / 2, 1)) {
                continue;
            }
            float start = edge(form, from);
            float end = edge(form, to);
            point(buffer, x(start, from), 0, z(start, from), from - turn, 1, progress);
            point(buffer, x(end, to), 0, z(end, to), to - turn, 1, progress);
            point(buffer, x(end, to), height, z(end, to), to - turn, 0, progress);
            point(buffer, x(start, from), height, z(start, from), from - turn, 0, progress);
        }
    }

    /** Draws a wall of light rising around a round zone. */
    void light(RenderType type, int turnTicks, float progress) {
        if (progress <= 0) {
            return;
        }
        if (countdown != null) {
            countdownLight(type, ZoneForm.ROUND, turnTicks, progress, countdown);
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(type);
        float turn = turn(turnTicks);
        float height = LIGHT_HEIGHT * progress;
        float fromX = x(limit, turn);
        float fromZ = z(limit, turn);
        for (int i = 0; i < LIGHT_SEGMENTS; i++) {
            float from = (float) i / LIGHT_SEGMENTS;
            float to = (float) (i + 1) / LIGHT_SEGMENTS;
            float toX = x(limit, to + turn);
            float toZ = z(limit, to + turn);
            point(buffer, fromX, 0, fromZ, from, 1, progress);
            point(buffer, toX, 0, toZ, to, 1, progress);
            point(buffer, toX, height, toZ, to, 0, progress);
            point(buffer, fromX, height, fromZ, from, 0, progress);
            fromX = toX;
            fromZ = toZ;
        }
    }

    /** Draws walls of light rising around a square zone, moving along it. */
    void squareLight(RenderType type, int turnTicks, float progress) {
        if (progress <= 0) {
            return;
        }
        if (countdown != null) {
            countdownLight(type, ZoneForm.SQUARE, turnTicks, progress, countdown);
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(type);
        float height = LIGHT_HEIGHT * progress;
        for (int side = 0; side < 4; side++) {
            // From a corner of the square to the next one
            float x = side == 0 || side == 3 ? -limit : limit;
            float z = side < 2 ? -limit : limit;
            float nextX = side < 2 ? limit : -limit;
            float nextZ = side == 1 || side == 2 ? limit : -limit;
            float u = turn(turnTicks) + side / 4f;
            point(buffer, x, 0, z, u, 1, progress);
            point(buffer, nextX, 0, nextZ, u + 0.25f, 1, progress);
            point(buffer, nextX, height, nextZ, u + 0.25f, 0, progress);
            point(buffer, x, height, z, u, 0, progress);
        }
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
