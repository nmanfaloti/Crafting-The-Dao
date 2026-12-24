package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Nine Thunders: the nine drums of the god of thunder, from which lightning leaps to a jagged ring
 * through the runes. Pictures come from {@code art/formations/thunder_textures.py}.
 */
final class ThunderCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_thunder", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("thunder_lines");
    private static final RenderType DRUM = CirclePainter.glow("thunder_drum");
    private static final RenderType BOLT = CirclePainter.glow("thunder_bolt");
    private static final RenderType WISPS = CirclePainter.glow("thunder_wisps");

    private static final int DRUMS = 9;
    /** Distance of the drums, as a share of that of the corners. */
    private static final float DRUM_DISTANCE = 0.5f;
    private static final float DRUM_SIZE = 1.3f;
    /** A drum grows for a moment when lightning leaves it. */
    private static final float DRUM_BEAT = 0.25f;

    private static final int BOLT_TICKS = 72;
    /** Share of this time during which the lightning of a drum is seen. */
    private static final float BOLT_SHARE = 0.16f;
    private static final float BOLT_GAP = 0.6f;
    private static final float BOLT_WIDTH = 0.9f;
    /** The drums do not strike one after the other. */
    private static final int BEAT_STEP = 4;

    private static final int TEETH = 36;
    private static final float TOOTH = 0.34f;
    private static final float INNER_RING = 0.75f;
    private static final float LIGHT_OFFSET = 0.7f;
    private static final int LIGHT_TURN = 300;
    // Rows of the picture of the lines
    private static final int THICK = 0;
    private static final int VIOLET = 1;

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
        float drums = runes * DRUM_DISTANCE;
        float shownDrums = CirclePainter.part(activation, 0, 0.5f) * DRUMS;
        float shownBolts = CirclePainter.part(activation, 0.7f, 1);
        painter.ring(LINES, VIOLET, drums, CirclePainter.part(activation, 0, 0.5f));
        for (int i = 0; i < DRUMS; i++) {
            float turn = (float) i / DRUMS - 0.25f; // The first one to the north
            float beat = beat(painter, i);
            painter.tile(DRUM, CirclePainter.x(drums, turn), CirclePainter.z(drums, turn),
                    DRUM_SIZE * (1 + DRUM_BEAT * beat * shownBolts), 0, 1, Mth.clamp(shownDrums - i, 0, 1));
            if (beat > 0 && shownBolts == 1) {
                painter.strip(BOLT, new End(drums, turn, BOLT_GAP), new End(runes, turn, 0), 1, BOLT_WIDTH * beat, 0, 1,
                        0, 1);
            }
        }
        float ring = CirclePainter.part(activation, 0.3f, 0.9f);
        drawTeeth(painter, runes, ring);
        painter.ring(LINES, VIOLET, runes - INNER_RING, ring);
        painter.light(WISPS, runes + LIGHT_OFFSET, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    /** Strength of the lightning of a drum now, from 1 when it leaves to 0. */
    private static float beat(CirclePainter painter, int drum) {
        float time = (painter.time() % BOLT_TICKS + painter.partialTick()) / BOLT_TICKS;
        float way = Mth.frac(time + (float) (drum * BEAT_STEP % DRUMS) / DRUMS);
        return Math.max(0, 1 - way / BOLT_SHARE);
    }

    private static void drawTeeth(CirclePainter painter, float distance, float shown) {
        for (int i = 0; i < TEETH * 2 && i < shown * TEETH * 2; i++) {
            painter.line(LINES, THICK, tooth(distance, i), tooth(distance, i + 1), 1);
        }
    }

    private static End tooth(float distance, int point) {
        return new End(distance + (point % 2 == 0 ? -TOOTH : TOOTH), point / (TEETH * 2f), 0);
    }
}
