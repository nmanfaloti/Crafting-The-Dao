package net.ctd.ctdmod.client.render.formation;


import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Concealment: mountains stand around a folded veil, inside broken rings that fade away. Pictures come
 * from {@code art/formations/veil_textures.py}.
 */
final class VeilCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_veil", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("veil_lines");
    private static final RenderType MOUNTAINS = CirclePainter.glow("veil_mountains");
    private static final RenderType WISPS = CirclePainter.glow("veil_wisps");
    /** Share of the distance of the corners. */
    private static final float MOUNTAIN_RADIUS = 0.66f;
    private static final int MOUNTAIN_TURN = 3600;
    private static final int RINGS = 3;
    private static final float RING_STEP = 0.34f;
    /** Pieces of a broken ring. */
    private static final int PIECES = 24;
    private static final float PIECE_LENGTH = 0.55f;
    private static final int RING_TURN = 1800;
    /** Ticks for the light to go around, and what is left where it is not. */
    private static final int FADE_TICKS = 160;
    private static final float FADE_WAVES = 3;
    private static final float LIGHT_OFFSET = 0.8f;
    private static final int LIGHT_TURN = 1200;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public float reach(int radius) {
        return radius * Mth.SQRT_OF_TWO + LIGHT_OFFSET;
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float runes = radius * Mth.SQRT_OF_TWO;
        painter.picture(MOUNTAINS, runes * MOUNTAIN_RADIUS, MOUNTAIN_TURN, CirclePainter.part(activation, 0, 0.6f));
        for (int ring = 0; ring < RINGS; ring++) {
            drawBrokenRing(painter, runes - RING_STEP * (RINGS - 1 - ring * 2) / 2, ring,
                    CirclePainter.part(activation, 0.3f + 0.1f * ring, 0.8f + 0.1f * ring));
        }
        painter.light(WISPS, runes + LIGHT_OFFSET, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    /** Pieces that come and go, each ring turning the other way than the one before. */
    private static void drawBrokenRing(CirclePainter painter, float distance, int ring, float shown) {
        float time = painter.time() % (RING_TURN * FADE_TICKS) + painter.partialTick();
        float turn = (ring % 2 == 0 ? time : -time) / RING_TURN;
        for (int i = 0; i < PIECES && i < shown * PIECES; i++) {
            float from = turn + (i + ring / (float) RINGS) / PIECES;
            float light = 0.5f + 0.5f * Mth.sin((time / FADE_TICKS + FADE_WAVES * i / PIECES) * Mth.TWO_PI);
            float length = PIECE_LENGTH * light / PIECES;
            painter.line(LINES, ring, new CirclePainter.End(distance, from - length, 0),
                    new CirclePainter.End(distance, from + length, 0), Math.min(1, shown * PIECES - i));
        }
    }
}
