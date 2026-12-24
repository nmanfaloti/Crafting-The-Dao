package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Blood Sacrifice: claws close on the centre, to which drops flow along veins from a beating ring.
 * Pictures come from {@code art/formations/blood_textures.py}.
 */
final class BloodCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_blood", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("blood_lines");
    private static final RenderType SEAL = CirclePainter.glow("blood_seal");
    private static final RenderType DROP = CirclePainter.glow("blood_drop");
    private static final RenderType WISPS = CirclePainter.glow("blood_wisps");

    /** Radius of the formation for which the seal was drawn. */
    private static final float DESIGN_RADIUS = 3;
    private static final float SEAL_RADIUS = 2.9f;
    private static final int SEAL_TURN = -2400;

    /** Two beats of a heart, then a rest. */
    private static final int HEART_TICKS = 40;
    private static final float BEAT = 0.12f;
    private static final float SECOND_BEAT = 0.25f;
    private static final float BEAT_LENGTH = 0.15f;

    private static final int VEINS = 12;
    private static final int VEIN_POINTS = 14;
    private static final float VEIN_START = 1.35f;
    private static final float VEIN_WAVE = 0.03f;
    private static final int DROPS = 3;
    private static final int DROP_TICKS = 120;
    private static final float DROP_SIZE = 0.6f;

    private static final float RING_WIDTH = 0.42f;
    private static final float LIGHT_OFFSET = 0.6f;
    private static final int LIGHT_TURN = -2400;
    // Rows of the picture of the lines
    private static final int THICK = 0;
    private static final int THIN = 1;
    private static final int VEIN = 2;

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
        float beat = beat(part(painter, HEART_TICKS));
        painter.picture(SEAL, SEAL_RADIUS * Math.min(2, radius / DESIGN_RADIUS) * (1 - BEAT / 3 * beat), SEAL_TURN,
                CirclePainter.part(activation, 0, 0.5f));
        float veins = CirclePainter.part(activation, 0.3f, 0.8f);
        for (int i = 0; i < VEINS; i++) {
            drawVein(painter, i, runes, veins);
        }
        float ring = CirclePainter.part(activation, 0.4f, 0.9f);
        painter.ring(LINES, THICK, runes + BEAT * beat, ring);
        painter.ring(LINES, THIN, runes - RING_WIDTH, ring);
        painter.light(WISPS, runes + LIGHT_OFFSET, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    private static void drawVein(CirclePainter painter, int vein, float distance, float shown) {
        End from = vein(vein, distance, 0);
        for (int i = 1; i <= VEIN_POINTS * shown; i++) {
            End to = vein(vein, distance, (float) i / VEIN_POINTS);
            painter.line(LINES, VEIN, from, to, 1);
            from = to;
        }
        for (int i = 0; i < DROPS; i++) {
            float way = Mth.frac(part(painter, DROP_TICKS) + (float) i / DROPS + vein * 0.37f);
            End drop = vein(vein, distance, way);
            painter.tile(DROP, CirclePainter.x(drop.distance(), drop.turn()),
                    CirclePainter.z(drop.distance(), drop.turn()), DROP_SIZE, 0, 1, way < shown ? 1 : 0);
        }
    }

    /** A point of a vein, from the ring to the centre. */
    private static End vein(int vein, float distance, float way) {
        // Half a step aside: the runes are between two veins
        float turn = (vein + 0.5f) / VEINS + VEIN_WAVE * Mth.sin((way * 1.5f + vein * 0.5f) * Mth.TWO_PI) * (1 - way);
        return new End(Mth.lerp(way, distance, VEIN_START), turn, 0);
    }

    /** How strong the beat of the heart is, from 0 to 1. */
    private static float beat(float time) {
        float since = time < SECOND_BEAT ? time : time - SECOND_BEAT;
        return Math.max(0, 1 - since / BEAT_LENGTH);
    }

    /** How much of a movement that starts again every {@code ticks} is done. */
    private static float part(CirclePainter painter, int ticks) {
        return (painter.time() % ticks + painter.partialTick()) / ticks;
    }
}
