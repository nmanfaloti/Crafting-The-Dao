package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Celestial Eye: a great eye, its iris turning, looks around with a ray that sweeps the zone up to a
 * thin ring through the runes. Only the ring follows the size of the formation, which can be very large. Pictures come
 * from {@code art/formations/eye_textures.py}.
 */
final class EyeCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_eye", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("eye_lines");
    private static final RenderType EYE = CirclePainter.glow("eye_lids");
    private static final RenderType IRIS = CirclePainter.glow("eye_iris");
    private static final RenderType RAY = CirclePainter.glow("eye_ray");
    private static final RenderType WISPS = CirclePainter.glow("eye_wisps");

    private static final float EYE_RADIUS = 5;
    private static final float IRIS_RADIUS = 2.3f;
    private static final int IRIS_TURN = 800;
    /** It does not turn. */
    private static final int STILL = Integer.MAX_VALUE;

    private static final int SWEEP_TICKS = 200;
    private static final float RAY_WIDTH = 2.4f;

    private static final float RING_WIDTH = 0.3f;
    private static final int MARKS = 24;
    private static final float MARK_LENGTH = 0.8f;
    private static final float LIGHT_OFFSET = 0.5f;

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
        // Smaller only in a formation too small for it
        float scale = Math.min(1, runes / EYE_RADIUS);
        painter.picture(IRIS, IRIS_RADIUS * scale, IRIS_TURN, CirclePainter.part(activation, 0, 0.4f));
        painter.picture(EYE, EYE_RADIUS * scale, STILL, CirclePainter.part(activation, 0.2f, 0.6f));

        float ring = CirclePainter.part(activation, 0.4f, 0.9f);
        painter.ring(LINES, THICK, runes, ring);
        painter.ring(LINES, THIN, runes - RING_WIDTH, ring);
        for (int i = 0; i < MARKS; i++) {
            float turn = (i + 0.5f) / MARKS;
            painter.line(LINES, THIN, new End(runes - RING_WIDTH, turn, 0),
                    new End(runes - RING_WIDTH - MARK_LENGTH, turn, 0), Mth.clamp(ring * MARKS - i, 0, 1));
        }

        float sweep = (painter.time() % SWEEP_TICKS + painter.partialTick()) / SWEEP_TICKS;
        painter.strip(RAY, new End(IRIS_RADIUS * scale, sweep, 0), new End(runes, sweep, 0),
                CirclePainter.part(activation, 0.7f, 1), RAY_WIDTH, 0, 1, 0, 1);
        painter.light(WISPS, runes + LIGHT_OFFSET, SWEEP_TICKS * 8, CirclePainter.part(activation, 0.7f, 1));
    }
}
