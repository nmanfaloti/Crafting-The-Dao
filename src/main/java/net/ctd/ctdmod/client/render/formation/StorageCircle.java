package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Storage, which is a square: the grid of the Nine Palaces with the numbers of the Luo Shu, and a border
 * of coins and elements that goes through the runes. Pictures come from {@code art/formations/storage_textures.py}.
 */
final class StorageCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_storage", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("storage_lines");
    private static final RenderType NUMBERS = CirclePainter.glow("storage_numbers");
    private static final RenderType ELEMENTS = CirclePainter.glow("storage_elements");
    private static final RenderType COIN = CirclePainter.glow("storage_coin");
    private static final RenderType BEADS = CirclePainter.glow("storage_beads");
    private static final RenderType WISPS = CirclePainter.glow("storage_wisps");

    private static final int SIDES = 4;

    // Lines of the border, from the line of the runes
    private static final float INNER_LINE = -0.36f;
    private static final float OUTER_LINE = 0.36f;
    private static final float OUTER_EDGE = 0.48f;
    // The outer line stops at these distances from its corners and from the elements
    private static final float RUNE_GAP = 0.78f;
    private static final float ELEMENT_GAP = 0.2f;

    private static final float ELEMENT_SIZE = 1.2f;
    private static final float COIN_SIZE = 0.8f;
    /** Room for a coin on the border, between an element and a rune. */
    private static final float COIN_SPACING = 0.85f;
    private static final float COINS_START = 0.6f;
    private static final float COINS_END = 0.7f;

    /** Distance between the grid and the line of the runes. */
    private static final float GRID_MARGIN = 0.4f;
    /** The lines of the grid do not go under the central rune. */
    private static final float MIN_LINE_DISTANCE = 0.8f;
    private static final float DOUBLE_LINE = 0.13f;
    /** Size of the picture of a number in its square. */
    private static final float NUMBER_SIZE = 0.75f;
    private static final int NUMBER_COUNT = 8;

    private static final float BEADS_RADIUS = 1.3f;

    // Rows of the picture of the lines
    private static final int RED = 0;
    private static final int LIGHT_RED = 1;
    private static final int THIN_RED = 2;
    private static final int THIN_LIGHT_RED = 3;

    // Ticks for a full turn
    private static final int BEADS_TURN = 600;
    private static final int LIGHT_TURN = 1200;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public CirclePainter.Line limitLine() {
        return new CirclePainter.Line(LINES, THIN_RED);
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float grid = radius - GRID_MARGIN;
        float line = Math.max(grid / 3, MIN_LINE_DISTANCE);
        if (grid > line) {
            drawGrid(painter, grid, line, CirclePainter.part(activation, 0, 0.45f));
            drawNumbers(painter, grid, line, CirclePainter.part(activation, 0.15f, 0.55f));
        }
        painter.picture(BEADS, BEADS_RADIUS, BEADS_TURN, CirclePainter.part(activation, 0.25f, 0.55f));
        drawElements(painter, radius, CirclePainter.part(activation, 0.1f, 0.4f));
        drawBorder(painter, radius, CirclePainter.part(activation, 0.35f, 0.85f));
        painter.squareLight(WISPS, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    /** Draws the four double lines, growing from their middle. */
    private static void drawGrid(CirclePainter painter, float grid, float line, float progress) {
        for (int side = 0; side < SIDES; side++) {
            for (int way = -1; way <= 1; way += 2) {
                painter.line(LINES, LIGHT_RED, onSide(side, 0, line, 0), onSide(side, way * grid, line, 0), progress);
                painter.line(LINES, THIN_LIGHT_RED, onSide(side, 0, line + DOUBLE_LINE, 0),
                        onSide(side, way * grid, line + DOUBLE_LINE, 0), progress);
            }
        }
    }

    /** Draws the numbers one after the other, row by row from the north-west, around the central rune. */
    private static void drawNumbers(CirclePainter painter, float grid, float line, float progress) {
        float distance = (grid + line) / 2;
        float size = (grid - line) * NUMBER_SIZE;
        for (int number = 0; number < NUMBER_COUNT; number++) {
            int square = number < NUMBER_COUNT / 2 ? number : number + 1; // The rune is in the middle square
            painter.tile(NUMBERS, (square % 3 - 1) * distance, (square / 3 - 1) * distance, size, number,
                    NUMBER_COUNT, Mth.clamp(progress * NUMBER_COUNT - number, 0, 1));
        }
    }

    /** Draws the elements in the middle of the sides: water, wood, fire and metal, from the north. */
    private static void drawElements(CirclePainter painter, int radius, float progress) {
        for (int side = 0; side < SIDES; side++) {
            End middle = onSide(side, 0, radius, 0);
            painter.tile(ELEMENTS, x(middle), z(middle), ELEMENT_SIZE, side, SIDES, progress);
        }
    }

    /** Draws the sides one after the other, clockwise. */
    private static void drawBorder(CirclePainter painter, int radius, float progress) {
        for (int side = 0; side < SIDES; side++) {
            float shown = Mth.clamp(progress * SIDES - side, 0, 1);
            float inner = radius + INNER_LINE;
            float outer = radius + OUTER_LINE;
            float edge = radius + OUTER_EDGE;
            painter.line(LINES, THIN_RED, onSide(side, -edge, edge, 0), onSide(side, edge, edge, 0), shown);
            for (int half = 0; half < 2; half++) {
                float halfShown = Mth.clamp(shown * 2 - half, 0, 1);
                drawHalf(painter, side, half, inner, 0, halfShown);
                drawHalf(painter, side, half, outer, RUNE_GAP, halfShown);
            }
        }
        // Apart from the lines: the same picture several times in a row is sent only once
        for (int half = 0; half < SIDES * 2; half++) {
            drawCoins(painter, half / 2, half % 2, radius, Mth.clamp(progress * SIDES * 2 - half, 0, 1));
        }
    }

    private static void drawHalf(CirclePainter painter, int side, int half, float distance, float cornerGap,
            float progress) {
        End corner = onSide(side, half == 0 ? -distance : distance, distance, cornerGap);
        End middle = onSide(side, 0, distance, ELEMENT_GAP);
        painter.line(LINES, RED, half == 0 ? corner : middle, half == 0 ? middle : corner, progress);
    }

    private static void drawCoins(CirclePainter painter, int side, int half, int radius, float progress) {
        float length = radius - COINS_START - COINS_END;
        int count = Math.round(length / COIN_SPACING);
        for (int i = 0; i < count; i++) {
            float along = COINS_START + length * (i + 0.5f) / count;
            End coin = onSide(side, half == 0 ? -along : along, radius, 0);
            painter.tile(COIN, x(coin), z(coin), COIN_SIZE, 0, 1, progress);
        }
    }

    /**
     * A point next to a side of a square.
     *
     * @param side     north, east, south or west
     * @param along    position along the side from its middle, clockwise
     * @param distance from the centre to the side
     */
    private static End onSide(int side, float along, float distance, float gap) {
        return switch (side) {
            case 0 -> End.at(along, -distance, gap);
            case 1 -> End.at(distance, along, gap);
            case 2 -> End.at(-along, distance, gap);
            default -> End.at(-distance, -along, gap);
        };
    }

    private static float x(End end) {
        return CirclePainter.x(end.distance(), end.turn());
    }

    private static float z(End end) {
        return CirclePainter.z(end.distance(), end.turn());
    }
}
