package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * The great circle of a running formation: an eight-pointed star links the runes, and a band of characters goes
 * through them. The lines and the band keep their width whatever the size of the formation; the pictures of the
 * middle are stretched. Pictures come from {@code art/formations/circle_textures.py}.
 * <p>
 * Distances are in blocks from the central rune. Angles are in turns, clockwise from the east seen from above, so
 * the corner runes are at 1/8, 3/8, 5/8 and 7/8.
 */
final class FormationCircle {
    /** Height of the light rising around the circle. */
    static final float LIGHT_HEIGHT = 1.1f;

    private static final RenderType LINES = glow("circle_lines");
    private static final RenderType BAND = glow("circle_band");
    private static final RenderType TRIGRAMS = glow("circle_trigrams");
    private static final RenderType STAR = glow("circle_star");
    private static final RenderType WISPS = glow("circle_wisps");

    /** Radius of the formation for which the pictures were drawn. */
    private static final float DESIGN_RADIUS = 3;
    private static final float TRIGRAMS_RADIUS = 2.8f;
    private static final float STAR_RADIUS = 1.95f;
    /** Where the thin rays start, for the designed radius. */
    private static final float RAYS_START = 1.75f;
    /** The lines and the band stop at this distance from a corner rune. */
    private static final float RUNE_RADIUS = 0.52f;
    /** The band goes from this far inside the circle of the runes... */
    private static final float BAND_INSIDE = 0.7f;
    /** ...to this far outside. */
    private static final float BAND_OUTSIDE = 0.9f;
    /** Inner edge of the band, where the star touches it. */
    private static final float BAND_EDGE = 0.32f;
    private static final float LIGHT_OFFSET = 0.42f;

    /** Characters in the picture of the band, and the space for each. */
    private static final int BAND_CHARACTERS = 32;
    private static final float CHARACTER_WIDTH = 0.83f;

    /** Width of the picture of a line, with its halo. */
    private static final float LINE_WIDTH = 0.7f;
    // Rows of the picture of the lines
    private static final int LINE_ROWS = 4;
    private static final int WHITE = 0;
    private static final int JADE = 1;
    private static final int FAINT = 3;

    private static final int POINTS = 8;
    private static final int RAYS = 16;
    private static final int LIGHT_SEGMENTS = 64;

    // Ticks for a full turn
    private static final int TRIGRAMS_TURN = 600;
    private static final int STAR_TURN = 400;
    private static final int LIGHT_TURN = 900;

    private FormationCircle() {}

    private static RenderType glow(String name) {
        return FormationRenderTypes.glow(FormationVertices.texture("entity/formation/" + name));
    }

    /** How much the middle of the circle is stretched. */
    private static float scale(int radius) {
        return radius / DESIGN_RADIUS;
    }

    /** How far the circle goes from the centre. */
    static float reach(int radius) {
        return radius * Mth.SQRT_OF_TWO + BAND_OUTSIDE;
    }

    /** @param activation from 0 to 1; the parts appear one after the other, and leave in the opposite order */
    static void draw(PoseStack poseStack, MultiBufferSource buffers, int radius, float activation, long time,
            float partialTick) {
        float runes = radius * Mth.SQRT_OF_TWO;
        drawLines(buffers.getBuffer(LINES), poseStack.last(), runes, scale(radius), part(activation, 0, 0.45f));
        drawBand(buffers.getBuffer(BAND), poseStack.last(), runes, part(activation, 0.35f, 0.8f));
        drawPicture(poseStack, buffers.getBuffer(TRIGRAMS), TRIGRAMS_RADIUS * scale(radius),
                -turn(time, partialTick, TRIGRAMS_TURN), part(activation, 0.2f, 0.6f));
        drawPicture(poseStack, buffers.getBuffer(STAR), STAR_RADIUS * scale(radius),
                turn(time, partialTick, STAR_TURN), part(activation, 0.4f, 0.7f));
        drawLight(buffers.getBuffer(WISPS), poseStack.last(), runes + LIGHT_OFFSET,
                turn(time, partialTick, LIGHT_TURN), part(activation, 0.7f, 1));
    }

    /** Progress, from 0 to 1, of a part that appears between two moments of the activation. */
    private static float part(float activation, float from, float to) {
        return Mth.clamp((activation - from) / (to - from), 0, 1);
    }

    private static float turn(long time, float partialTick, int ticks) {
        return (time % ticks + partialTick) / ticks;
    }

    private static float x(float distance, float turn) {
        return distance * Mth.cos(turn * Mth.TWO_PI);
    }

    private static float z(float distance, float turn) {
        return distance * Mth.sin(turn * Mth.TWO_PI);
    }

    // LINES

    private static void drawLines(VertexConsumer buffer, PoseStack.Pose pose, float runes, float scale,
            float progress) {
        if (progress <= 0) {
            return;
        }
        for (int i = 0; i < POINTS; i++) {
            drawSide(buffer, pose, runes, i, i + 3, WHITE, progress); // Star with eight points
            if (isRune(i)) {
                drawSide(buffer, pose, runes, i, i + 2, JADE, progress); // Square of the zone
            }
        }
        for (int i = 0; i < RAYS; i++) {
            float turn = (float) i / RAYS;
            boolean toRune = i % 2 == 0 && isRune(i / 2);
            float start = RAYS_START * scale;
            float end = Mth.lerp(progress, start, runes - (toRune ? RUNE_RADIUS : BAND_EDGE));
            drawLine(buffer, pose, x(start, turn), z(start, turn), x(end, turn), z(end, turn), FAINT);
        }
    }

    /** Whether a point of the star is a corner rune. */
    private static boolean isRune(int point) {
        return point % 2 != 0;
    }

    /** Draws a line from one point of the star towards another, stopping at the edge of the runes. */
    private static void drawSide(VertexConsumer buffer, PoseStack.Pose pose, float runes, int from, int to, int row,
            float progress) {
        float fromTurn = (float) from / POINTS;
        float toTurn = (float) to / POINTS;
        float fromDistance = isRune(from) ? runes : runes - BAND_EDGE;
        float toDistance = isRune(to) ? runes : runes - BAND_EDGE;
        float startX = x(fromDistance, fromTurn);
        float startZ = z(fromDistance, fromTurn);
        float wayX = x(toDistance, toTurn) - startX;
        float wayZ = z(toDistance, toTurn) - startZ;
        float gap = RUNE_RADIUS / Mth.sqrt(wayX * wayX + wayZ * wayZ);
        float start = isRune(from) ? gap : 0;
        float end = Mth.lerp(progress, start, isRune(to) ? 1 - gap : 1);
        drawLine(buffer, pose, startX + wayX * start, startZ + wayZ * start, startX + wayX * end,
                startZ + wayZ * end, row);
    }

    private static void drawLine(VertexConsumer buffer, PoseStack.Pose pose, float x0, float z0, float x1, float z1,
            int row) {
        float length = Mth.sqrt((x1 - x0) * (x1 - x0) + (z1 - z0) * (z1 - z0));
        if (length <= 0) {
            return;
        }
        float sideX = -(z1 - z0) / length * LINE_WIDTH / 2;
        float sideZ = (x1 - x0) / length * LINE_WIDTH / 2;
        // Half a pixel inside its row, to not catch the colour of the next one
        float v0 = (row + 1 / 128f) / LINE_ROWS;
        float v1 = (row + 127 / 128f) / LINE_ROWS;
        addGlow(buffer, pose, x0 + sideX, 0, z0 + sideZ, 0, v0, 1);
        addGlow(buffer, pose, x0 - sideX, 0, z0 - sideZ, 0, v1, 1);
        addGlow(buffer, pose, x1 - sideX, 0, z1 - sideZ, 1, v1, 1);
        addGlow(buffer, pose, x1 + sideX, 0, z1 + sideZ, 1, v0, 1);
    }

    // BAND

    /** Draws the four arcs going from rune to rune, each with whole characters. */
    private static void drawBand(VertexConsumer buffer, PoseStack.Pose pose, float runes, float progress) {
        if (progress <= 0) {
            return;
        }
        float gap = (float) (2 * Math.asin(RUNE_RADIUS / (2 * runes)) / Mth.TWO_PI);
        float length = 0.25f - 2 * gap;
        int characters = Math.max(1, Math.round(length * Mth.TWO_PI * runes / CHARACTER_WIDTH));
        int segments = 2 * characters;
        for (int arc = 0; arc < 4; arc++) {
            float start = 0.125f + 0.25f * arc + gap;
            for (int i = 0; i < segments && i < progress * segments; i++) {
                float end = Math.min(i + 1, progress * segments);
                float u = (arc * characters + i / 2) % BAND_CHARACTERS;
                addBandEdge(buffer, pose, runes, start + length * i / segments, (u + i % 2 / 2f), true);
                addBandEdge(buffer, pose, runes, start + length * end / segments, (u + i % 2 / 2f + (end - i) / 2),
                        false);
            }
        }
    }

    private static void addBandEdge(VertexConsumer buffer, PoseStack.Pose pose, float runes, float turn,
            float character, boolean outsideFirst) {
        float u = character / BAND_CHARACTERS;
        for (int i = 0; i < 2; i++) {
            boolean outside = outsideFirst == (i == 0);
            float distance = outside ? runes + BAND_OUTSIDE : runes - BAND_INSIDE;
            addGlow(buffer, pose, x(distance, turn), 0, z(distance, turn), u, outside ? 0 : 1, 1);
        }
    }

    // PICTURES AND LIGHT

    private static void drawPicture(PoseStack poseStack, VertexConsumer buffer, float radius, float turn,
            float progress) {
        if (progress <= 0) {
            return;
        }
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(-turn * Mth.TWO_PI));
        FormationVertices.addDisc(buffer, poseStack.last(), radius * Mth.lerp(progress, 0.5f, 1), 1, progress,
                LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }

    private static void drawLight(VertexConsumer buffer, PoseStack.Pose pose, float distance, float turn,
            float progress) {
        if (progress <= 0) {
            return;
        }
        for (int i = 0; i < LIGHT_SEGMENTS; i++) {
            float from = (float) i / LIGHT_SEGMENTS;
            float to = (float) (i + 1) / LIGHT_SEGMENTS;
            addLight(buffer, pose, distance, from, turn, 0, progress);
            addLight(buffer, pose, distance, to, turn, 0, progress);
            addLight(buffer, pose, distance, to, turn, LIGHT_HEIGHT * progress, progress);
            addLight(buffer, pose, distance, from, turn, LIGHT_HEIGHT * progress, progress);
        }
    }

    private static void addLight(VertexConsumer buffer, PoseStack.Pose pose, float distance, float around,
            float turn, float y, float alpha) {
        addGlow(buffer, pose, x(distance, around + turn), y, z(distance, around + turn), around, y == 0 ? 1 : 0,
                alpha);
    }

    private static void addGlow(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u,
            float v, float alpha) {
        FormationVertices.add(buffer, pose, x, y, z, u, v, 1, alpha, LightTexture.FULL_BRIGHT);
    }
}
