package net.ctd.ctdmod.client.render.formation;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Puppet Army: a cogwheel turning around crossed threads, which hold eight seals of warriors. Pictures
 * come from {@code art/formations/puppet_textures.py}.
 */
final class PuppetCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_puppet", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("puppet_lines");
    private static final RenderType THREADS = CirclePainter.glow("puppet_threads");
    private static final RenderType GEAR = CirclePainter.glow("puppet_gear");
    private static final RenderType SEAL = CirclePainter.glow("puppet_seal");
    private static final RenderType WISPS = CirclePainter.glow("puppet_wisps");
    private static final int COUNT = 8;
    // Shares of the distance of the corners
    private static final float THREADS_RADIUS = 0.52f;
    private static final float GEAR_RADIUS = 0.7f;
    private static final float KNOTS_DISTANCE = 0.49f;
    private static final float SEAL_DISTANCE = 0.82f;
    private static final float SEAL_SIZE = 0.31f;
    private static final float SEAL_EDGE = 0.67f;
    /** Between the two threads that hold a seal, in turns. */
    private static final float THREADS_GAP = 0.007f;
    private static final int GEAR_TURN = 1600;
    private static final int WISPS_TURN = 900;
    private static final float RING_WIDTH = 0.35f;
    // Rows of the picture of the lines
    private static final int COPPER = 0;
    private static final int JADE = 1;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public CirclePainter.Line limitLine() {
        return new CirclePainter.Line(LINES, JADE);
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float outside = radius * Mth.SQRT_OF_TWO;
        painter.turnedPicture(THREADS, outside * THREADS_RADIUS, 0, CirclePainter.part(activation, 0, 0.4f));
        painter.picture(GEAR, outside * GEAR_RADIUS, GEAR_TURN, CirclePainter.part(activation, 0.1f, 0.5f));
        float seals = CirclePainter.part(activation, 0.3f, 0.9f) * COUNT;
        for (int i = 0; i < COUNT; i++) {
            float shown = Mth.clamp(seals - i, 0, 1);
            float turn = (float) i / COUNT;
            for (int side = -1; side <= 1; side += 2) {
                float shifted = turn + side * THREADS_GAP;
                painter.line(LINES, JADE, new CirclePainter.End(outside * KNOTS_DISTANCE, shifted, 0),
                        new CirclePainter.End(outside * SEAL_EDGE, shifted, 0), shown);
            }
            float between = (i + 0.5f) / COUNT;
            painter.line(LINES, COPPER, new CirclePainter.End(outside * GEAR_RADIUS, between, 0),
                    new CirclePainter.End(outside - RING_WIDTH, between, 0), shown);
        }
        // Apart from the lines: the same picture several times in a row is sent only once
        for (int i = 0; i < COUNT; i++) {
            drawSeal(painter, outside, (float) i / COUNT, Mth.clamp(seals - i, 0, 1));
        }
        float ring = CirclePainter.part(activation, 0.4f, 1);
        painter.ring(LINES, COPPER, outside, ring);
        painter.ring(LINES, JADE, outside - RING_WIDTH, ring);
        painter.light(WISPS, WISPS_TURN, CirclePainter.part(activation, 0.7f, 1));
    }

    /** The warrior of a seal has its feet towards the centre. */
    private static void drawSeal(CirclePainter painter, float outside, float turn, float shown) {
        float x = CirclePainter.x(outside * SEAL_DISTANCE, turn);
        float z = CirclePainter.z(outside * SEAL_DISTANCE, turn);
        float half = outside * SEAL_SIZE / 2;
        float sideX = -CirclePainter.z(half, turn);
        float sideZ = CirclePainter.x(half, turn);
        painter.strip(SEAL, CirclePainter.End.at(x - sideX, z - sideZ, 0),
                CirclePainter.End.at(x + sideX, z + sideZ, 0), shown, half * 2, 0, 1, 0, 1);
    }
}
