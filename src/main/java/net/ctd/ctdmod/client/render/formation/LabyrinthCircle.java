package net.ctd.ctdmod.client.render.formation;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Eight Trigrams Labyrinth: a maze turning slowly in an octagon, with a trigram in front of each of its
 * eight doors. Pictures come from {@code art/formations/labyrinth_textures.py}. The lights of the doors are drawn by
 * {@link DoorLayer}.
 */
final class LabyrinthCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_labyrinth", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("labyrinth_lines");
    private static final RenderType MAZE = CirclePainter.glow("labyrinth_maze");
    private static final RenderType TRIGRAMS = CirclePainter.glow("labyrinth_trigrams");
    private static final int SIDES = 8;
    /** Share of the distance of the corners. */
    private static final float MAZE_RADIUS = 0.62f;
    private static final int MAZE_TURN = 2400;
    private static final float TRIGRAM_DISTANCE = 0.8f;
    private static final float TRIGRAM_SIZE = 0.24f;
    /** In blocks. The labyrinths of structures are so large that their trigrams would hide the ground. */
    private static final float MAX_TRIGRAM_SIZE = 8;
    private static final float RING_WIDTH = 0.35f;
    // Rows of the picture of the lines
    private static final int COPPER = 0;
    private static final int CREAM = 1;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public CirclePainter.Line limitLine() {
        return new CirclePainter.Line(LINES, CREAM);
    }

    @Override
    public float height(int zoneHeight) {
        return DoorLayer.HEIGHT;
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float runes = radius * Mth.SQRT_OF_TWO;
        painter.picture(MAZE, runes * MAZE_RADIUS, MAZE_TURN, CirclePainter.part(activation, 0, 0.5f));
        float trigrams = CirclePainter.part(activation, 0.3f, 0.8f) * SIDES;
        float sides = CirclePainter.part(activation, 0.4f, 1) * SIDES;
        for (int i = 0; i < SIDES; i++) {
            float turn = (float) i / SIDES;
            painter.tile(TRIGRAMS, CirclePainter.x(runes * TRIGRAM_DISTANCE, turn),
                    CirclePainter.z(runes * TRIGRAM_DISTANCE, turn), Math.min(runes * TRIGRAM_SIZE, MAX_TRIGRAM_SIZE), i, SIDES,
                    Mth.clamp(trigrams - i, 0, 1));
            float shown = Mth.clamp(sides - i, 0, 1);
            drawSide(painter, runes, turn, CREAM, shown);
            drawSide(painter, runes - RING_WIDTH, turn, COPPER, shown);
        }
    }

    /** A side of the octagon, from a corner to the next one. */
    private static void drawSide(CirclePainter painter, float distance, float turn, int row, float shown) {
        painter.line(LINES, row, new CirclePainter.End(distance, turn, 0),
                new CirclePainter.End(distance, turn + 1f / SIDES, 0), shown);
    }
}
