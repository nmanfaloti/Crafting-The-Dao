package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Qi Gathering: an eight-pointed star links the runes, and a band of characters goes through them. The
 * lines and the band keep their width whatever the size of the formation; the pictures of the middle are stretched.
 * Pictures come from {@code art/formations/circle_textures.py}.
 */
final class QiGatheringCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_center", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("circle_lines");
    private static final RenderType BAND = CirclePainter.glow("circle_band");
    private static final RenderType TRIGRAMS = CirclePainter.glow("circle_trigrams");
    private static final RenderType STAR = CirclePainter.glow("circle_star");
    private static final RenderType WISPS = CirclePainter.glow("circle_wisps");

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

    // Rows of the picture of the lines
    private static final int WHITE = 0;
    private static final int JADE = 1;
    private static final int FAINT = 3;

    private static final int POINTS = 8;
    private static final int RAYS = 16;

    // Ticks for a full turn
    private static final int TRIGRAMS_TURN = -600;
    private static final int STAR_TURN = 400;
    private static final int LIGHT_TURN = 900;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public float reach(int radius) {
        return radius * Mth.SQRT_OF_TWO + BAND_OUTSIDE;
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float runes = radius * Mth.SQRT_OF_TWO;
        float scale = radius / DESIGN_RADIUS;
        drawLines(painter, runes, scale, CirclePainter.part(activation, 0, 0.45f));
        drawBand(painter, runes, CirclePainter.part(activation, 0.35f, 0.8f));
        painter.picture(TRIGRAMS, TRIGRAMS_RADIUS * scale, TRIGRAMS_TURN, CirclePainter.part(activation, 0.2f, 0.6f));
        painter.picture(STAR, STAR_RADIUS * scale, STAR_TURN, CirclePainter.part(activation, 0.4f, 0.7f));
        painter.light(WISPS, runes + LIGHT_OFFSET, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    private static void drawLines(CirclePainter painter, float runes, float scale, float progress) {
        for (int i = 0; i < POINTS; i++) {
            painter.line(LINES, WHITE, point(runes, i), point(runes, i + 3), progress); // Star with eight points
            if (isRune(i)) {
                painter.line(LINES, JADE, point(runes, i), point(runes, i + 2), progress); // Square of the zone
            }
        }
        for (int i = 0; i < RAYS; i++) {
            float turn = (float) i / RAYS;
            boolean toRune = i % 2 == 0 && isRune(i / 2);
            painter.line(LINES, FAINT, new End(RAYS_START * scale, turn, 0),
                    new End(runes, turn, toRune ? RUNE_RADIUS : BAND_EDGE), progress);
        }
    }

    /** Whether a point of the star is a corner rune. */
    private static boolean isRune(int point) {
        return point % 2 != 0;
    }

    /** A point of the star: the edge of a rune, or of the band. */
    private static End point(float runes, int point) {
        float turn = (float) point / POINTS;
        return isRune(point) ? new End(runes, turn, RUNE_RADIUS) : new End(runes - BAND_EDGE, turn, 0);
    }

    /** Draws the four arcs going from rune to rune, each with whole characters. */
    private static void drawBand(CirclePainter painter, float runes, float progress) {
        if (progress <= 0) {
            return;
        }
        VertexConsumer buffer = painter.buffers().getBuffer(BAND);
        float gap = (float) (2 * Math.asin(RUNE_RADIUS / (2 * runes)) / Mth.TWO_PI);
        float length = 0.25f - 2 * gap;
        int characters = Math.max(1, Math.round(length * Mth.TWO_PI * runes / CHARACTER_WIDTH));
        int segments = 2 * characters;
        for (int arc = 0; arc < 4; arc++) {
            float start = 0.125f + 0.25f * arc + gap;
            for (int i = 0; i < segments && i < progress * segments; i++) {
                float end = Math.min(i + 1, progress * segments);
                float u = (arc * characters + i / 2) % BAND_CHARACTERS;
                addBandEdge(painter, buffer, runes, start + length * i / segments, (u + i % 2 / 2f), true);
                addBandEdge(painter, buffer, runes, start + length * end / segments, (u + i % 2 / 2f + (end - i) / 2),
                        false);
            }
        }
    }

    private static void addBandEdge(CirclePainter painter, VertexConsumer buffer, float runes,
            float turn, float character, boolean outsideFirst) {
        float u = character / BAND_CHARACTERS;
        for (int i = 0; i < 2; i++) {
            boolean outside = outsideFirst == (i == 0);
            float distance = outside ? runes + BAND_OUTSIDE : runes - BAND_INSIDE;
            painter.point(buffer, CirclePainter.x(distance, turn), 0, CirclePainter.z(distance, turn), u,
                    outside ? 0 : 1, 1);
        }
    }
}
