package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Gravity Domain: squares sink without end into the centre, as if the ground was falling into a well,
 * inside a heavy square frame. Pictures come from {@code art/formations/gravity_textures.py}.
 */
final class GravityCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_gravity", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("gravity_lines");
    private static final RenderType WEIGHTS = CirclePainter.glow("gravity_weights");
    private static final RenderType WISPS = CirclePainter.glow("gravity_wisps");

    private static final int SIDES = 4;
    private static final int SINKING_SQUARES = 4;
    /** Ticks a square takes to go from the frame to the centre. */
    private static final int SINKING_TICKS = 160;
    private static final float SMALLEST_SQUARE = 0.9f;
    /** Share of its way during which a square appears, and then disappears. */
    private static final float FADING = 0.15f;

    private static final float WEIGHTS_RADIUS = 1.7f;
    private static final int WEIGHTS_TURN = -1600;

    private static final float FRAME_WIDTH = 0.36f;
    private static final float LIGHT_OFFSET = 0.6f;
    private static final int LIGHT_TURN = -1600;

    // Rows of the picture of the lines
    private static final int THICK = 0;
    private static final int THIN = 1;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public float reach(int radius) {
        return (radius + LIGHT_OFFSET) * Mth.SQRT_OF_TWO;
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        painter.picture(WEIGHTS, WEIGHTS_RADIUS, WEIGHTS_TURN, CirclePainter.part(activation, 0, 0.4f));
        float frame = CirclePainter.part(activation, 0.3f, 0.8f);
        drawSquare(painter, THICK, radius + FRAME_WIDTH, 0, frame);
        drawSquare(painter, THIN, radius - FRAME_WIDTH, 0, frame);
        float time = (painter.time() % SINKING_TICKS + painter.partialTick()) / SINKING_TICKS;
        for (int i = 0; i < SINKING_SQUARES; i++) {
            float way = (time + (float) i / SINKING_SQUARES) % 1;
            float shown = Math.min(1, Math.min(way, 1 - way) / FADING) * CirclePainter.part(activation, 0.5f, 1);
            // Faster and faster, and turning by an eighth
            float distance = Mth.lerp(way * way, radius - FRAME_WIDTH, SMALLEST_SQUARE);
            drawSquare(painter, THIN, distance / Mth.lerp(way, 1, Mth.SQRT_OF_TWO), way / 8, shown);
        }
        painter.squareLight(WISPS, radius + LIGHT_OFFSET, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    /** Draws the sides from their middle. */
    private static void drawSquare(CirclePainter painter, int row, float distance, float turn, float shown) {
        float corner = distance * Mth.SQRT_OF_TWO;
        for (int side = 0; side < SIDES; side++) {
            float middle = turn + (float) side / SIDES;
            End from = new End(distance, middle, 0);
            painter.line(LINES, row, from, new End(corner, middle + 1f / 8, 0), shown);
            painter.line(LINES, row, from, new End(corner, middle - 1f / 8, 0), shown);
        }
    }
}
