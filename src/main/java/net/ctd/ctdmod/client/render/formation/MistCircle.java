package net.ctd.ctdmod.client.render.formation;


import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Mist of Illusion: clouds drift both ways around a face that has none, between two wavering rings.
 * Pictures come from {@code art/formations/mist_textures.py}.
 */
final class MistCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_mist", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("mist_lines");
    private static final RenderType SWIRL = CirclePainter.glow("mist_swirl");
    private static final RenderType CLOUD = CirclePainter.glow("mist_cloud");
    private static final RenderType WISPS = CirclePainter.glow("mist_wisps");
    private static final float SWIRL_RADIUS = 0.5f;
    private static final int SWIRL_TURN = 1400;
    /** Clouds for each block of distance. */
    private static final float CLOUDS_PER_BLOCK = 1.6f;
    private static final float CLOUD_SIZE = 1.5f;
    private static final int CLOUD_TURN = 2600;
    private static final float INNER_CLOUDS = 0.68f;
    private static final int WAVES = 12;
    private static final float WAVE = 0.18f;
    private static final int WAVE_POINTS = 72;
    private static final float LIGHT_OFFSET = 0.8f;
    private static final int LIGHT_TURN = 900;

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
        painter.picture(SWIRL, runes * SWIRL_RADIUS, SWIRL_TURN, CirclePainter.part(activation, 0, 0.5f));
        drawClouds(painter, runes * INNER_CLOUDS, CLOUD_TURN, CirclePainter.part(activation, 0.2f, 0.7f));
        drawClouds(painter, runes, -CLOUD_TURN, CirclePainter.part(activation, 0.4f, 0.9f));
        drawWave(painter, runes * (INNER_CLOUDS + 1) / 2, CirclePainter.part(activation, 0.3f, 1));
        painter.light(WISPS, runes + LIGHT_OFFSET, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    private static void drawClouds(CirclePainter painter, float distance, int turnTicks, float shown) {
        int count = Math.round(distance * CLOUDS_PER_BLOCK);
        float turn = Math.signum(turnTicks) * (painter.time() % Math.abs(turnTicks) + painter.partialTick())
                / Math.abs(turnTicks);
        for (int i = 0; i < count; i++) {
            float at = turn + (float) i / count;
            painter.tile(CLOUD, CirclePainter.x(distance, at), CirclePainter.z(distance, at), CLOUD_SIZE, i % 3, 3,
                    Mth.clamp(shown * count - i, 0, 1));
        }
    }

    private static void drawWave(CirclePainter painter, float distance, float shown) {
        for (int i = 0; i < WAVE_POINTS && i < shown * WAVE_POINTS; i++) {
            painter.line(LINES, 0, wavePoint(painter, distance, i), wavePoint(painter, distance, i + 1), 1);
        }
    }

    private static CirclePainter.End wavePoint(CirclePainter painter, float distance, int point) {
        float turn = (float) point / WAVE_POINTS;
        float move = (painter.time() % CLOUD_TURN + painter.partialTick()) / CLOUD_TURN * WAVES;
        return new CirclePainter.End(distance + WAVE * Mth.sin((turn * WAVES + move) * Mth.TWO_PI), turn, 0);
    }
}
