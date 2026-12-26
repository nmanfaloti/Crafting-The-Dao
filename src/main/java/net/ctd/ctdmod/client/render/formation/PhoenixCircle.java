package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Phoenix Nirvana: the tail of the phoenix turns in a ring of flames, from which little feathers rise.
 * Pictures come from {@code art/formations/phoenix_textures.py}.
 */
final class PhoenixCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_phoenix", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("phoenix_lines");
    private static final RenderType TAIL = CirclePainter.glow("phoenix_tail");
    private static final RenderType EMBER = CirclePainter.glow("phoenix_ember");
    private static final RenderType WISPS = CirclePainter.glow("phoenix_wisps");

    /** Distance of the corners for which the tail was drawn. */
    private static final float DESIGN_DISTANCE = 2 * Mth.SQRT_OF_TWO;
    private static final float TAIL_RADIUS = 2.7f;
    private static final int TAIL_TURN = 900;

    // The flames: waves whose tops lean as they turn
    private static final int FLAMES = 18;
    private static final int FLAME_POINTS = 6;
    private static final float FLAME_HEIGHT = 0.45f;
    private static final int FLAME_TURN = 1200;
    private static final int FLICKER_TICKS = 30;
    private static final float FLICKER = 0.12f;

    private static final int EMBERS = 14;
    private static final int EMBER_TICKS = 70;
    private static final float EMBER_HEIGHT = 2.2f;
    private static final float EMBER_SIZE = 0.6f;
    /** Turns between two feathers that leave one after the other. */
    private static final float EMBER_STEP = 0.382f;

    private static final int LIGHT_TURN = 400;
    // Rows of the picture of the lines
    private static final int THICK = 0;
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
    public float reach(int radius) {
        return radius * Mth.SQRT_OF_TWO + FLAME_HEIGHT + FLICKER;
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float runes = radius * Mth.SQRT_OF_TWO;
        painter.picture(TAIL, TAIL_RADIUS * runes / DESIGN_DISTANCE, TAIL_TURN,
                CirclePainter.part(activation, 0, 0.6f));
        float ring = CirclePainter.part(activation, 0.3f, 0.9f);
        painter.ring(LINES, GOLD, runes, ring);
        drawFlames(painter, runes, ring);
        float light = CirclePainter.part(activation, 0.7f, 1);
        painter.light(WISPS, LIGHT_TURN, light);
        painter.light(WISPS, -LIGHT_TURN, light);
        for (int i = 0; i < EMBERS; i++) {
            drawEmber(painter, runes, i, light);
        }
    }

    private static void drawFlames(CirclePainter painter, float distance, float shown) {
        int points = FLAMES * FLAME_POINTS;
        End from = flame(painter, distance, 0);
        for (int i = 1; i <= points * shown; i++) {
            End to = flame(painter, distance, i);
            painter.line(LINES, THICK, from, to, 1);
            from = to;
        }
    }

    /** Each flame goes up slowly, then falls at once. */
    private static End flame(CirclePainter painter, float distance, int point) {
        float share = (float) (point % FLAME_POINTS) / FLAME_POINTS;
        float flicker = FLICKER * Mth.sin((part(painter, FLICKER_TICKS) + point * 0.31f) * Mth.TWO_PI);
        return new End(distance + share * share * (FLAME_HEIGHT + flicker) / 0.7f,
                (float) point / (FLAMES * FLAME_POINTS) + part(painter, FLAME_TURN), 0);
    }

    private static void drawEmber(CirclePainter painter, float distance, int ember, float shown) {
        float way = Mth.frac(part(painter, EMBER_TICKS) + (float) ember / EMBERS);
        float turn = ember * EMBER_STEP + way / 8;
        painter.poseStack().pushPose();
        painter.poseStack().translate(0, way * EMBER_HEIGHT, 0);
        painter.tile(EMBER, CirclePainter.x(distance, turn), CirclePainter.z(distance, turn), EMBER_SIZE, 0, 1,
                shown * Mth.sin(way * Mth.PI));
        painter.poseStack().popPose();
    }

    /** How much of a movement that starts again every {@code ticks} is done. */
    private static float part(CirclePainter painter, int ticks) {
        return (painter.time() % ticks + painter.partialTick()) / ticks;
    }
}
