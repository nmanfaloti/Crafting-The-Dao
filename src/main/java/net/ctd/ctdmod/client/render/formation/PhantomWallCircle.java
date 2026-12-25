package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Phantom Wall: a round wall turning to mist on one side, in a square of bricks that come and go.
 * Pictures come from {@code art/formations/phantom_textures.py}.
 */
final class PhantomWallCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_phantom", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("phantom_lines");
    private static final RenderType WALL = CirclePainter.glow("phantom_wall");
    private static final RenderType BRICK = CirclePainter.glow("phantom_brick");
    private static final RenderType WISPS = CirclePainter.glow("phantom_wisps");
    /** Share of the distance to the sides. */
    private static final float WALL_RADIUS = 0.92f;
    private static final int WALL_TURN = 3000;
    /** The rows of bricks on each side of the edge. */
    private static final int ROWS = 2;
    private static final float ROW_HEIGHT = 0.5f;
    /** Bricks for each block of a side. */
    private static final int BRICKS = 1;
    /** Ticks for the mist to go around the square, and how many times it is there. */
    private static final int MIST_TICKS = 400;
    private static final int MIST_WAVES = 3;
    private static final int SIDES = 4;
    private static final int WISPS_TURN = 1600;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public CirclePainter.Line limitLine() {
        return new CirclePainter.Line(LINES, 0);
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        painter.picture(WALL, radius * WALL_RADIUS, WALL_TURN, CirclePainter.part(activation, 0, 0.6f));
        float built = CirclePainter.part(activation, 0.3f, 0.9f);
        for (int side = 0; side < SIDES; side++) {
            for (int row = 0; row < ROWS; row++) {
                drawRow(painter, radius, side, row, built);
            }
            float turn = (side + 0.5f) / SIDES;
            float corner = (radius + ROWS * ROW_HEIGHT / 2) * Mth.SQRT_OF_TWO;
            painter.line(LINES, 0, new CirclePainter.End(corner, turn, 0),
                    new CirclePainter.End(corner, turn + 1f / SIDES, 0), built);
        }
        painter.squareLight(WISPS, WISPS_TURN,
                CirclePainter.part(activation, 0.7f, 1));
    }

    /** Bricks laid along a side of the square, each row shifted by half a brick. */
    private static void drawRow(CirclePainter painter, int radius, int side, int row, float built) {
        int count = 2 * radius * BRICKS;
        float along = 1f / BRICKS;
        float from = radius + (row - ROWS / 2f) * ROW_HEIGHT;
        float mist = (painter.time() % MIST_TICKS + painter.partialTick()) / MIST_TICKS;
        VertexConsumer buffer = painter.buffers().getBuffer(BRICK);
        for (int i = 0; i < count && i < built * count; i++) {
            float start = -radius + (i + row / 2f) * along;
            float place = (side + (float) i / count) / SIDES;
            float wave = 0.5f + 0.5f * Mth.sin((mist + MIST_WAVES * place) * Mth.TWO_PI);
            float alpha = Math.min(1, built * count - i) * wave * wave;
            point(painter, buffer, side, start, from, 0, 1, alpha);
            point(painter, buffer, side, start + along, from, 1, 1, alpha);
            point(painter, buffer, side, start + along, from + ROW_HEIGHT, 1, 0, alpha);
            point(painter, buffer, side, start, from + ROW_HEIGHT, 0, 0, alpha);
        }
    }

    /** Adds a point given along a side and out from the centre. */
    private static void point(CirclePainter painter, VertexConsumer buffer, int side, float along, float out, float u,
            float v, float alpha) {
        float x = switch (side) {
            case 0 -> out;
            case 1 -> -along;
            case 2 -> -out;
            default -> along;
        };
        float z = switch (side) {
            case 0 -> along;
            case 1 -> out;
            case 2 -> -along;
            default -> -out;
        };
        painter.point(buffer, x, 0, z, u, v, alpha);
    }
}
