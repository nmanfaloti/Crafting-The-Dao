package net.ctd.ctdmod.client.render.formation;

import net.minecraft.client.renderer.RenderType;

/**
 * Circle of the Teleportation: a whirl that opens once the formation is linked, the seven stars of the Big Dipper and
 * the ring of the 28 lunar mansions. Pictures come from {@code art/formations/teleportation_textures.py}.
 */
final class TeleportationCircle implements FormationCircle {
    private static final RunePicture CENTER_RUNE = RunePicture.of("rune_teleportation", 1);
    private static final RenderType LINES = CirclePainter.glow("teleportation_lines");
    private static final RenderType WHIRL = CirclePainter.glow("teleportation_whirl");
    private static final RenderType STARS = CirclePainter.glow("teleportation_stars");
    private static final RenderType MANSIONS = CirclePainter.glow("teleportation_mansions");

    /** Radius of the formation for which the pictures were drawn. */
    private static final float DESIGN_RADIUS = 2;
    private static final float WHIRL_RADIUS = 2.35f;
    /** While it is closed. */
    private static final float SMALL_WHIRL_RADIUS = 1.3f;
    private static final float STARS_RADIUS = 2.53f;
    private static final float MANSIONS_RADIUS = 3.45f;

    /** Row of the picture of the lines. */
    private static final int LIMIT_LINE = 2;

    // Ticks for a full turn
    private static final int WHIRL_TURN = 160;
    private static final int SMALL_WHIRL_TURN = 900;
    private static final int STARS_TURN = -2400;
    /** The ring leaves room for the runes, so it does not turn. */
    private static final int STILL = Integer.MAX_VALUE;

    /** Between two pictures lying on each other, in blocks. */
    private static final float LAYER = 0.004f;

    @Override
    public RunePicture centerRune() {
        return CENTER_RUNE;
    }

    @Override
    public CirclePainter.Line limitLine() {
        return new CirclePainter.Line(LINES, LIMIT_LINE);
    }

    @Override
    public float reach(int radius) {
        return MANSIONS_RADIUS * radius / DESIGN_RADIUS;
    }

    @Override
    public void draw(CirclePainter painter, int radius, float activation) {
        float scale = radius / DESIGN_RADIUS;
        float whirl = CirclePainter.part(activation, 0, 0.4f);
        painter.poseStack().pushPose();
        painter.poseStack().translate(0, -3 * LAYER, 0); // Under the central rune
        painter.picture(WHIRL, SMALL_WHIRL_RADIUS * scale, SMALL_WHIRL_TURN, whirl * (1 - painter.ready()));
        painter.picture(WHIRL, WHIRL_RADIUS * scale, WHIRL_TURN, whirl * painter.ready());
        painter.poseStack().translate(0, LAYER, 0);
        painter.picture(STARS, STARS_RADIUS * scale, STARS_TURN, CirclePainter.part(activation, 0.25f, 0.65f));
        painter.poseStack().translate(0, LAYER, 0);
        painter.picture(MANSIONS, MANSIONS_RADIUS * scale, STILL, CirclePainter.part(activation, 0.5f, 1));
        painter.poseStack().popPose();
    }
}
