package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Ten Thousand Swords: eight long blades point outwards from a wheel of swords, inside a ring that goes
 * through the runes. Pictures come from {@code art/formations/sword_textures.py}.
 */
final class SwordCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_swords", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("sword_lines");
    private static final RenderType WHEEL = CirclePainter.glow("sword_wheel");
    private static final RenderType BLADE = CirclePainter.glow("sword_blade");
    private static final RenderType WISPS = CirclePainter.glow("sword_wisps");

    /** Radius of the formation for which the wheel was drawn. */
    private static final float DESIGN_RADIUS = 3;
    private static final float WHEEL_RADIUS = 2.2f;
    private static final int WHEEL_TURN = 500;

    private static final int BLADES = 8;
    private static final float BLADE_START = 1.35f;
    private static final float BLADE_WIDTH = 0.9f;
    /** Between the point of a blade and the ring. */
    private static final float BLADE_GAP = 0.6f;

    private static final float RING_WIDTH = 0.36f;
    private static final float LIGHT_OFFSET = 0.6f;
    private static final int LIGHT_TURN = 500;

    // Rows of the picture of the lines
    private static final int SILVER = 0;
    private static final int GOLD = 1;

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
        painter.picture(WHEEL, WHEEL_RADIUS * radius / DESIGN_RADIUS, WHEEL_TURN,
                CirclePainter.part(activation, 0, 0.4f));
        float blades = CirclePainter.part(activation, 0.2f, 0.7f);
        for (int i = 0; i < BLADES; i++) {
            // Half a step aside: the runes are between two blades
            float turn = (i + 0.5f) / BLADES;
            painter.strip(BLADE, new End(BLADE_START, turn, 0), new End(runes - BLADE_GAP, turn, 0),
                    Mth.clamp(blades * 2 - (float) i / BLADES, 0, 1), BLADE_WIDTH, 0, 1, 0, 1);
        }
        float ring = CirclePainter.part(activation, 0.4f, 0.9f);
        painter.ring(LINES, SILVER, runes - RING_WIDTH, ring);
        painter.ring(LINES, GOLD, runes + RING_WIDTH, ring);
        painter.light(WISPS, runes + LIGHT_OFFSET, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }
}
