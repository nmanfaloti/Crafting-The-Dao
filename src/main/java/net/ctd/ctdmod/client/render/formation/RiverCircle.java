package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the River of Time: a dial with the twelve hours of the day and its two hands, around which a river flows
 * through the runes. Pictures come from {@code art/formations/river_textures.py}.
 */
final class RiverCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_river", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("river_lines");
    private static final RenderType DIAL = CirclePainter.glow("river_dial");
    private static final RenderType HANDS = CirclePainter.glow("river_hands");
    private static final RenderType WISPS = CirclePainter.glow("river_wisps");

    /** Radius of the formation for which the dial was drawn. */
    private static final float DESIGN_RADIUS = 3;
    private static final float DIAL_RADIUS = 2.9f;
    /** It does not turn. */
    private static final int STILL = Integer.MAX_VALUE;

    private static final int LONG_HAND_TICKS = 120;
    private static final int SHORT_HAND_TICKS = LONG_HAND_TICKS * 12;
    private static final float HAND_START = 1.05f;
    private static final float LONG_HAND = 0.72f;
    private static final float SHORT_HAND = 0.56f;
    private static final float HAND_WIDTH = 0.5f;

    // The river: streams that cross each other
    private static final int STREAMS = 3;
    private static final int POINTS = 128;
    private static final int[] WAVES = {8, 11, 14};
    private static final float[] WAVE_HEIGHTS = {0.42f, 0.3f, 0.2f};
    private static final int[] FLOW_TICKS = {80, 60, 50};

    private static final float LIGHT_OFFSET = 0.75f;
    private static final int LIGHT_TURN = 500;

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
        float dial = DIAL_RADIUS * Math.min(2, radius / DESIGN_RADIUS);
        painter.picture(DIAL, dial, STILL, CirclePainter.part(activation, 0, 0.5f));
        float hands = CirclePainter.part(activation, 0.5f, 0.8f);
        drawHand(painter, SHORT_HAND_TICKS, dial * SHORT_HAND, 0, hands);
        drawHand(painter, LONG_HAND_TICKS, dial * LONG_HAND, 0.5f, hands);
        for (int stream = 0; stream < STREAMS; stream++) {
            drawStream(painter, stream, runes, CirclePainter.part(activation, 0.3f, 0.9f));
        }
        painter.light(WISPS, runes + LIGHT_OFFSET, LIGHT_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    private static void drawHand(CirclePainter painter, int ticks, float length, float row, float shown) {
        float turn = part(painter, ticks) - 0.25f; // From the north
        painter.strip(HANDS, new End(HAND_START, turn, 0), new End(length, turn, 0), shown, HAND_WIDTH, 0, 1, row,
                row + 0.5f);
    }

    private static void drawStream(CirclePainter painter, int stream, float distance, float shown) {
        float flow = part(painter, FLOW_TICKS[stream]);
        End from = bank(stream, distance, 0, flow);
        for (int i = 1; i <= POINTS * shown; i++) {
            End to = bank(stream, distance, (float) i / POINTS, flow);
            painter.line(LINES, stream, from, to, 1);
            from = to;
        }
    }

    private static End bank(int stream, float distance, float turn, float flow) {
        return new End(distance + WAVE_HEIGHTS[stream] * Mth.sin((turn * WAVES[stream] - flow) * Mth.TWO_PI), turn, 0);
    }

    /** How much of a movement that starts again every {@code ticks} is done. */
    private static float part(CirclePainter painter, int ticks) {
        return (painter.time() % ticks + painter.partialTick()) / ticks;
    }
}
