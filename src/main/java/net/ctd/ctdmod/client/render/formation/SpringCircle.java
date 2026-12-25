package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Eternal Spring: a great plum flower, whose petals fly away to a garland of flowers that goes through
 * the runes. Pictures come from {@code art/formations/spring_textures.py}.
 */
final class SpringCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_spring", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("spring_lines");
    private static final RenderType FLOWER = CirclePainter.glow("spring_flower");
    private static final RenderType BLOSSOM = CirclePainter.glow("spring_blossom");
    private static final RenderType PETALS = CirclePainter.glow("spring_petals");
    private static final RenderType WISPS = CirclePainter.glow("spring_wisps");

    /** Radius of the formation for which the flower was drawn. */
    private static final float DESIGN_RADIUS = 3;
    private static final float FLOWER_RADIUS = 2.6f;
    private static final int FLOWER_TURN = 2400;

    /** Turns of the stem of the garland around its ring, and its distance to it. */
    private static final int WAVES = 20;
    private static final float WAVE_HEIGHT = 0.3f;
    private static final int POINTS_PER_WAVE = 8;
    private static final float BLOSSOM_SIZE = 0.95f;

    private static final int FLYING_PETALS = 18;
    private static final int FLIGHT_TICKS = 240;
    private static final float PETAL_SIZE = 0.55f;
    /** Part of a turn a petal makes on its way. */
    private static final float DRIFT = 0.35f;
    /** Pictures of a petal, each turned a bit more. */
    private static final int PETAL_FRAMES = 8;
    /** Share of its way during which a petal appears, and then disappears. */
    private static final float FADING = 0.2f;

    private static final float LIGHT_OFFSET = 0.55f;
    private static final int LIGHT_TURN = 2400;

    // Rows of the picture of the lines
    private static final int STEM = 0;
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
        float flower = FLOWER_RADIUS * Math.min(2, radius / DESIGN_RADIUS);
        painter.picture(FLOWER, flower, FLOWER_TURN, CirclePainter.part(activation, 0, 0.5f));
        painter.ring(LINES, THIN, runes, CirclePainter.part(activation, 0.3f, 0.8f));
        drawGarland(painter, runes, CirclePainter.part(activation, 0.4f, 0.9f));
        drawPetals(painter, flower / 2, runes, CirclePainter.part(activation, 0.7f, 1));
        painter.light(WISPS, runes + LIGHT_OFFSET, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    private static void drawGarland(CirclePainter painter, float distance, float shown) {
        int points = WAVES * POINTS_PER_WAVE;
        for (int i = 0; i < points * shown; i++) {
            painter.line(LINES, STEM, stem(distance, i, points), stem(distance, i + 1, points), 1);
        }
        for (int i = 0; i < WAVES; i++) {
            float turn = (i + 0.25f) / WAVES;
            painter.tile(BLOSSOM, CirclePainter.x(distance, turn), CirclePainter.z(distance, turn), BLOSSOM_SIZE,
                    i % 2, 2, Mth.clamp(shown * WAVES - i, 0, 1));
        }
    }

    private static End stem(float distance, int point, int points) {
        float turn = (float) point / points;
        return new End(distance + WAVE_HEIGHT * Mth.cos(turn * WAVES * Mth.TWO_PI), turn, 0);
    }

    private static void drawPetals(CirclePainter painter, float from, float to, float shown) {
        float time = (painter.time() % FLIGHT_TICKS + painter.partialTick()) / FLIGHT_TICKS;
        for (int i = 0; i < FLYING_PETALS; i++) {
            // Steps of the golden ratio spread them without any visible order
            float way = Mth.frac(time + i * Mth.SQRT_OF_TWO);
            float turn = i * 0.618f + way * DRIFT;
            float distance = Mth.lerp(way, from, to);
            painter.tile(PETALS, CirclePainter.x(distance, turn), CirclePainter.z(distance, turn), PETAL_SIZE,
                    (int) (way * PETAL_FRAMES * 2 + i) % PETAL_FRAMES, PETAL_FRAMES,
                    shown * Math.min(1, Math.min(way, 1 - way) / FADING));
        }
    }
}
