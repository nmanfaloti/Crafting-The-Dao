package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Celestial Shield: a rampart with eight sides goes through the runes and the four guardians, two
 * crossed squares link them, and a turtle shell turns around the centre. Only the shell is stretched with the
 * formation. Pictures come from {@code art/formations/shield_textures.py}.
 */
final class CelestialShieldCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_shield", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("shield_lines");
    private static final RenderType MEANDER = CirclePainter.glow("shield_meander");
    private static final RenderType GUARDIANS = CirclePainter.glow("shield_guardians");
    private static final RenderType SHELL = CirclePainter.glow("shield_shell");
    private static final RenderType TICKS = CirclePainter.glow("shield_ticks");
    private static final RenderType WISPS = CirclePainter.glow("shield_wisps");

    /** Radius of the formation for which the shell was drawn. */
    private static final float DESIGN_RADIUS = 3;
    private static final float SHELL_RADIUS = 2.8f;
    private static final float TICKS_RADIUS = 1.3f;
    private static final float GUARDIAN_RADIUS = 0.6f;

    /** Runes and guardians, one after the other. */
    private static final int POINTS = 8;
    private static final int GUARDIAN_COUNT = 4;
    // The lines stop at these distances from their centres
    private static final float RUNE_GAP = 0.52f;
    private static final float GUARDIAN_GAP = 0.41f;

    // Walls of the rampart, from the circle of the runes
    private static final float INNER_WALL = -0.36f;
    private static final float OUTER_WALL = 0.36f;
    private static final float OUTER_EDGE = 0.48f;
    private static final float MEANDER_GAP = 0.66f;
    private static final float MEANDER_WIDTH = 0.72f;
    /** Length of a spiral, and how many the picture has. */
    private static final float SPIRAL_LENGTH = 0.32f;
    private static final int PICTURE_SPIRALS = 8;

    /** Distance between the two lines of the squares. */
    private static final float DOUBLE_LINE = 0.2f;

    // Rows of the picture of the lines
    private static final int WHITE = 0;
    private static final int AZURE = 1;
    private static final int THIN_WHITE = 2;
    private static final int THIN_AZURE = 3;

    // Ticks for a full turn
    private static final int SHELL_TURN = -900;
    private static final int TICKS_TURN = 600;
    private static final int LIGHT_TURN = 900;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public CirclePainter.Line limitLine() {
        return new CirclePainter.Line(LINES, THIN_AZURE);
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float runes = radius * Mth.SQRT_OF_TWO;
        drawSquares(painter, runes, CirclePainter.part(activation, 0, 0.45f));
        drawGuardians(painter, runes, CirclePainter.part(activation, 0.1f, 0.4f));
        painter.picture(SHELL, SHELL_RADIUS * radius / DESIGN_RADIUS, SHELL_TURN,
                CirclePainter.part(activation, 0.2f, 0.6f));
        drawRampart(painter, runes, CirclePainter.part(activation, 0.35f, 0.85f));
        painter.picture(TICKS, TICKS_RADIUS, TICKS_TURN, CirclePainter.part(activation, 0.5f, 0.8f));
        painter.light(WISPS, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    private static boolean isRune(int point) {
        return point % 2 != 0;
    }

    /** A rune or a guardian, or a point next to it, nearer to the centre or farther. */
    private static End point(float runes, int point, float offset) {
        return new End(runes + offset, (float) point / POINTS, isRune(point) ? RUNE_GAP : GUARDIAN_GAP);
    }

    private static void drawSquares(CirclePainter painter, float runes, float progress) {
        for (int i = 0; i < POINTS; i++) {
            painter.line(LINES, isRune(i) ? WHITE : AZURE, point(runes, i, 0), point(runes, i + 2, 0), progress);
            painter.line(LINES, isRune(i) ? THIN_WHITE : THIN_AZURE, point(runes, i, -DOUBLE_LINE),
                    point(runes, i + 2, -DOUBLE_LINE), progress);
        }
    }

    /** Draws the sides one after the other. */
    private static void drawRampart(CirclePainter painter, float runes, float progress) {
        float length = 2 * runes * Mth.sin(Mth.PI / POINTS) - 2 * MEANDER_GAP;
        int spirals = Math.max(1, Math.round(length / SPIRAL_LENGTH));
        for (int i = 0; i < POINTS; i++) {
            float side = Mth.clamp(progress * POINTS - i, 0, 1);
            painter.line(LINES, AZURE, point(runes, i, OUTER_WALL), point(runes, i + 1, OUTER_WALL), side);
            painter.line(LINES, AZURE, point(runes, i, INNER_WALL), point(runes, i + 1, INNER_WALL), side);
            painter.line(LINES, THIN_AZURE, point(runes, i, OUTER_EDGE), point(runes, i + 1, OUTER_EDGE), side);
        }
        // Apart from the lines: the same picture several times in a row is sent only once
        for (int i = 0; i < POINTS; i++) {
            float side = Mth.clamp(progress * POINTS - i, 0, 1);
            painter.strip(MEANDER, new End(runes, (float) i / POINTS, MEANDER_GAP),
                    new End(runes, (float) (i + 1) / POINTS, MEANDER_GAP), side, MEANDER_WIDTH, 0,
                    (float) spirals / PICTURE_SPIRALS, 0, 1);
        }
    }

    /** Draws the guardians side by side in their picture: east, south, west and north, their heads outside. */
    private static void drawGuardians(CirclePainter painter, float runes, float progress) {
        if (progress <= 0) {
            return;
        }
        VertexConsumer buffer = painter.buffers().getBuffer(GUARDIANS);
        for (int i = 0; i < GUARDIAN_COUNT; i++) {
            float outX = CirclePainter.x(1, (float) i / GUARDIAN_COUNT);
            float outZ = CirclePainter.z(1, (float) i / GUARDIAN_COUNT);
            for (int corner = 0; corner < 4; corner++) {
                boolean right = corner == 1 || corner == 2;
                boolean bottom = corner >= 2;
                float out = runes + (bottom ? -GUARDIAN_RADIUS : GUARDIAN_RADIUS);
                float side = right ? GUARDIAN_RADIUS : -GUARDIAN_RADIUS;
                painter.point(buffer, outX * out - outZ * side, 0, outZ * out + outX * side,
                        (float) (right ? i + 1 : i) / GUARDIAN_COUNT, bottom ? 1 : 0, progress);
            }
        }
    }
}
