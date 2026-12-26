package net.ctd.ctdmod.client.render.formation;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Extermination of Immortals: a wheel of blades, and four swords lying towards the four gates of a double
 * square. Pictures come from {@code art/formations/extermination_textures.py}. The swords standing over the gates are
 * drawn by {@link GiantSwordLayer}.
 */
final class ExterminationCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_extermination", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("extermination_lines");
    private static final RenderType WHEEL = CirclePainter.glow("extermination_wheel");
    private static final RenderType BLADE = CirclePainter.glow("extermination_blade");
    private static final int SIDES = 4;
    // Shares of the radius of the formation
    private static final float WHEEL_RADIUS = 0.46f;
    private static final float BLADE_START = 0.42f;
    private static final float BLADE_WIDTH = 0.2f;
    private static final int WHEEL_TURN = -900;
    /** Between the two squares. */
    private static final float GAP = 0.4f;
    // Rows of the picture of the lines
    private static final int BLOOD = 0;
    private static final int GOLD = 1;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public CirclePainter.Line limitLine() {
        return new CirclePainter.Line(LINES, BLOOD);
    }

    @Override
    public float height(int zoneHeight) {
        return GiantSwordLayer.TOP;
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        painter.picture(WHEEL, radius * WHEEL_RADIUS, WHEEL_TURN, CirclePainter.part(activation, 0, 0.5f));
        float blades = CirclePainter.part(activation, 0.3f, 0.7f);
        float squares = CirclePainter.part(activation, 0.5f, 1);
        float corners = radius * Mth.SQRT_OF_TWO;
        for (int side = 0; side < SIDES; side++) {
            float gate = (float) side / SIDES;
            painter.strip(BLADE, new CirclePainter.End(radius * BLADE_START, gate, 0),
                    new CirclePainter.End(radius, gate, 0), blades, radius * BLADE_WIDTH, 0, 1, 0, 1);
        }
        // Apart from the blades: the same picture several times in a row is sent only once
        for (int side = 0; side < SIDES; side++) {
            float gate = (float) side / SIDES;
            float corner = gate + 0.5f / SIDES;
            drawSide(painter, BLOOD, corners + GAP, corner, squares);
            drawSide(painter, GOLD, corners - GAP, corner, squares);
            drawSide(painter, BLOOD, radius, gate, squares); // From a gate to the next one
        }
    }

    private static void drawSide(CirclePainter painter, int row, float distance, float turn, float shown) {
        painter.line(LINES, row, new CirclePainter.End(distance, turn, 0),
                new CirclePainter.End(distance, turn + 1f / SIDES, 0), shown);
    }
}
