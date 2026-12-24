package net.ctd.ctdmod.client.render.formation;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Serene Heart: a lotus on still water, from which slow ripples go to a thin ring through the runes.
 * Pictures come from {@code art/formations/lotus_textures.py}.
 */
final class LotusCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_lotus", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("lotus_lines");
    private static final RenderType LOTUS = CirclePainter.glow("lotus_petals");
    private static final RenderType RIPPLE = CirclePainter.glow("lotus_ripple");
    private static final RenderType PEARLS = CirclePainter.glow("lotus_pearl");
    private static final RenderType WISPS = CirclePainter.glow("lotus_wisps");

    /** Radius of the formation for which the lotus was drawn. */
    private static final float DESIGN_RADIUS = 3;
    private static final float LOTUS_RADIUS = 3;
    private static final int LOTUS_TURN = 6000;
    /** The lotus opens and closes a little, as if it was breathing. */
    private static final int BREATH_TICKS = 160;
    private static final float BREATH = 0.04f;

    private static final int RIPPLES = 3;
    private static final int RIPPLE_TICKS = 300;

    private static final float RING_WIDTH = 0.45f;
    private static final int PEARL_COUNT = 16;
    private static final float PEARL_SIZE = 0.7f;
    private static final float LIGHT_OFFSET = 0.5f;
    private static final int LIGHT_TURN = 6000;

    // Rows of the picture of the lines
    private static final int THICK = 0;
    private static final int THIN = 1;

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
        float lotus = LOTUS_RADIUS * Math.min(2, radius / DESIGN_RADIUS);
        float breath = 1 + BREATH * Mth.sin(part(painter, BREATH_TICKS) * Mth.TWO_PI);
        painter.picture(LOTUS, lotus * breath, LOTUS_TURN, CirclePainter.part(activation, 0, 0.5f));

        float ripples = CirclePainter.part(activation, 0.5f, 1);
        for (int i = 0; i < RIPPLES; i++) {
            float way = Mth.frac(part(painter, RIPPLE_TICKS) + (float) i / RIPPLES);
            // The picture grows from half its size as it appears: only its light must change here
            float shown = ripples * Mth.sin(way * Mth.PI);
            painter.picture(RIPPLE, Mth.lerp(way, lotus / 2, runes) / Mth.lerp(shown, 0.5f, 1), LOTUS_TURN, shown);
        }

        float ring = CirclePainter.part(activation, 0.4f, 0.9f);
        painter.ring(LINES, THICK, runes, ring);
        painter.ring(LINES, THIN, runes - RING_WIDTH, ring);
        for (int i = 0; i < PEARL_COUNT; i++) {
            float turn = (i + 0.5f) / PEARL_COUNT;
            float distance = runes - RING_WIDTH / 2;
            painter.tile(PEARLS, CirclePainter.x(distance, turn), CirclePainter.z(distance, turn), PEARL_SIZE, 0, 1,
                    Mth.clamp(ring * PEARL_COUNT - i, 0, 1));
        }
        painter.light(WISPS, runes + LIGHT_OFFSET, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    /** How much of a movement that starts again every {@code ticks} is done. */
    private static float part(CirclePainter painter, int ticks) {
        return (painter.time() % ticks + painter.partialTick()) / ticks;
    }
}
