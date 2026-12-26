package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Five Elements Prison: the five elements at the points of a star, chained to a square of bars. The bars
 * rise around the zone while it holds someone. Pictures come from {@code art/formations/prison_textures.py}.
 */
final class PrisonCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_prison", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("prison_lines");
    private static final RenderType ELEMENTS = CirclePainter.glow("prison_elements");
    private static final RenderType CHAIN = CirclePainter.glow("prison_chain");
    private static final RenderType BARS = CirclePainter.glow("prison_bars");
    private static final int COUNT = 5;
    /** From a point of the star to the one it is linked to. */
    private static final int STAR_STEP = 2;
    /** Share of the radius of the formation. */
    private static final float ELEMENT_DISTANCE = 0.68f;
    private static final float ELEMENT_SIZE = 1.5f;
    private static final float ELEMENT_ROOM = 0.6f;
    private static final float CHAIN_WIDTH = 0.5f;
    /** Links of a chain in its picture. */
    private static final float CHAIN_LENGTH = 2;
    /** From the top of the zone, for the feet of the prisoners, to the top of the walls. */
    private static final float WALL_OVERHANG = 1.5f;
    /** Blocks covered by the picture of the bars. */
    private static final float BARS_LENGTH = 4;
    /** The same upwards. The picture stretches a little to end at the top. */
    private static final float BARS_HEIGHT = 5.5f;
    private static final float WALL_ALPHA = 0.75f;
    // Rows of the picture of the lines
    private static final int IRON = 0;
    private static final int GOLD = 1;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public CirclePainter.Line limitLine() {
        return new CirclePainter.Line(LINES, GOLD);
    }

    @Override
    public float height(int zoneHeight) {
        return zoneHeight + WALL_OVERHANG;
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float elements = radius * ELEMENT_DISTANCE;
        float star = CirclePainter.part(activation, 0, 0.5f);
        painter.ring(LINES, GOLD, elements, star);
        float shown = CirclePainter.part(activation, 0.2f, 0.7f) * COUNT;
        for (int i = 0; i < COUNT; i++) {
            float turn = pointTurn(i);
            painter.line(LINES, GOLD, new CirclePainter.End(elements, turn, ELEMENT_ROOM),
                    new CirclePainter.End(elements, pointTurn(i + STAR_STEP), ELEMENT_ROOM), star);
        }
        // Apart from the lines: the same picture several times in a row is sent only once
        for (int i = 0; i < COUNT; i++) {
            float turn = pointTurn(i);
            painter.tile(ELEMENTS, CirclePainter.x(elements, turn), CirclePainter.z(elements, turn), ELEMENT_SIZE, i,
                    COUNT, Mth.clamp(shown - i, 0, 1));
        }
        drawSquare(painter, radius, CirclePainter.part(activation, 0.4f, 1));
    }

    @Override
    public void drawDangers(CirclePainter painter, int radius, int zoneHeight, float activation) {
        drawWalls(painter, painter.limit(), height(zoneHeight), painter.ready() * activation);
    }

    /** The first one to the north. */
    private static float pointTurn(int point) {
        return (float) (point % COUNT) / COUNT - 0.25f;
    }

    private static void drawSquare(CirclePainter painter, int radius, float shown) {
        float corners = radius * Mth.SQRT_OF_TWO;
        for (int side = 0; side < 4; side++) {
            CirclePainter.End from = new CirclePainter.End(corners, side / 4f + 0.125f, ELEMENT_ROOM);
            CirclePainter.End to = new CirclePainter.End(corners, side / 4f + 0.375f, ELEMENT_ROOM);
            painter.strip(CHAIN, from, to, shown, CHAIN_WIDTH, 0, radius * 2 / CHAIN_LENGTH, 0, 1);
        }
        for (int side = 0; side < 4; side++) {
            painter.line(LINES, IRON, new CirclePainter.End(corners + 1, side / 4f + 0.125f, 0),
                    new CirclePainter.End(corners + 1, side / 4f + 0.375f, 0), shown);
        }
    }

    private static void drawWalls(CirclePainter painter, float distance, float fullHeight, float shown) {
        if (shown <= 0) {
            return;
        }
        VertexConsumer buffer = painter.buffers().getBuffer(BARS);
        float height = fullHeight * shown;
        int rows = Math.max(1, Math.round(fullHeight / BARS_HEIGHT));
        float length = distance * 2 / BARS_LENGTH;
        for (int side = 0; side < 4; side++) {
            float x = side == 0 || side == 3 ? -distance : distance;
            float z = side < 2 ? -distance : distance;
            float nextX = side < 2 ? distance : -distance;
            float nextZ = side == 1 || side == 2 ? distance : -distance;
            painter.point(buffer, x, 0, z, 0, rows, WALL_ALPHA);
            painter.point(buffer, nextX, 0, nextZ, length, rows, WALL_ALPHA);
            painter.point(buffer, nextX, height, nextZ, length, 0, WALL_ALPHA);
            painter.point(buffer, x, height, z, 0, 0, WALL_ALPHA);
        }
    }
}
