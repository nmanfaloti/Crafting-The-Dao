package net.ctd.ctdmod.client.render.formation;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Circle of the Spiritual Source: streams of Qi going round towards the centre, in a ring of clouds. The clouds are
 * linked to the streams once the formation is linked to a Great Protection. Pictures come from
 * {@code art/formations/source_textures.py}.
 */
final class SourceCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_source", 1.3f);
    private static final RenderType LINES = CirclePainter.glow("source_lines");
    private static final RenderType STREAMS = CirclePainter.glow("source_streams");
    private static final RenderType CLOUD = CirclePainter.glow("source_cloud");
    private static final RenderType WISPS = CirclePainter.glow("source_wisps");
    private static final int COUNT = 8;
    // Shares of the distance of the corners
    private static final float STREAMS_RADIUS = 0.66f;
    private static final float CLOUD_DISTANCE = 0.84f;
    private static final float CLOUD_SIZE = 0.22f;
    private static final int STREAMS_TURN = 700;
    private static final int WISPS_TURN = 900;
    private static final float RING_WIDTH = 0.35f;
    // Rows of the picture of the lines
    private static final int AZURE = 0;
    private static final int LILAC = 1;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public CirclePainter.Line limitLine() {
        return new CirclePainter.Line(LINES, LILAC);
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float outside = radius * Mth.SQRT_OF_TWO;
        painter.picture(STREAMS, outside * STREAMS_RADIUS, STREAMS_TURN, CirclePainter.part(activation, 0, 0.5f));
        float clouds = CirclePainter.part(activation, 0.3f, 0.8f) * COUNT;
        float distance = outside * CLOUD_DISTANCE;
        for (int i = 0; i < COUNT; i++) {
            float turn = (i + 0.5f) / COUNT;
            painter.tile(CLOUD, CirclePainter.x(distance, turn), CirclePainter.z(distance, turn),
                    outside * CLOUD_SIZE, 0, 1, Mth.clamp(clouds - i, 0, 1));
            float ray = (float) i / COUNT;
            painter.line(LINES, LILAC, new CirclePainter.End(outside * STREAMS_RADIUS, ray, 0),
                    new CirclePainter.End(outside, ray, 0), painter.ready() * activation);
        }
        float ring = CirclePainter.part(activation, 0.4f, 1);
        painter.ring(LINES, AZURE, outside, ring);
        painter.ring(LINES, LILAC, outside - RING_WIDTH, ring);
        painter.light(WISPS, WISPS_TURN, CirclePainter.part(activation, 0.7f, 1));
    }
}
