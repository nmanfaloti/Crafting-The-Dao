package net.ctd.ctdmod.client.render.formation;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Great Sect Protection: the shell of the black tortoise in a ring of eight shields. The rays between
 * them appear once a formation is linked. Pictures come from {@code art/formations/protection_textures.py}. The links
 * themselves are drawn by {@link LinkLayer}.
 */
final class ProtectionCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_protection", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("protection_lines");
    private static final RenderType SHELL = CirclePainter.glow("protection_shell");
    private static final RenderType SHIELD = CirclePainter.glow("protection_shield");
    private static final RenderType WISPS = CirclePainter.glow("protection_wisps");
    private static final int COUNT = 8;
    // Shares of the distance of the corners
    private static final float SHELL_RADIUS = 0.6f;
    private static final float SHIELD_DISTANCE = 0.82f;
    private static final float SHIELD_SIZE = 0.24f;
    private static final int SHELL_TURN = 3000;
    private static final int WISPS_TURN = 1800;
    private static final float RING_WIDTH = 0.35f;
    // Rows of the picture of the lines
    private static final int GOLD = 0;
    private static final int TEAL = 1;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public CirclePainter.Line limitLine() {
        return new CirclePainter.Line(LINES, TEAL);
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float outside = radius * Mth.SQRT_OF_TWO;
        painter.picture(SHELL, outside * SHELL_RADIUS, SHELL_TURN, CirclePainter.part(activation, 0, 0.5f));
        float shields = CirclePainter.part(activation, 0.3f, 0.8f) * COUNT;
        float distance = outside * SHIELD_DISTANCE;
        for (int i = 0; i < COUNT; i++) {
            float turn = (i + 0.5f) / COUNT;
            painter.tile(SHIELD, CirclePainter.x(distance, turn), CirclePainter.z(distance, turn),
                    outside * SHIELD_SIZE, 0, 1, Mth.clamp(shields - i, 0, 1));
            float ray = (float) i / COUNT;
            painter.line(LINES, GOLD, new CirclePainter.End(outside * SHELL_RADIUS, ray, 0),
                    new CirclePainter.End(outside, ray, 0), painter.ready() * activation);
        }
        float ring = CirclePainter.part(activation, 0.4f, 1);
        painter.ring(LINES, GOLD, outside, ring);
        painter.ring(LINES, TEAL, outside - RING_WIDTH, ring);
        painter.light(WISPS, WISPS_TURN, CirclePainter.part(activation, 0.7f, 1));
    }
}
