package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.hud.ToxicityGauge;

/** The toxicity, over the end of the bar of Qi, or of the one of life where the techniques took that place. */
final class ToxicityPart implements HudPart {
    private static final int UP = 53;

    @Override
    public void draw(Frame frame) {
        int right = frame.narrow() ? -Frame.SIDE_NEAR : Frame.SIDE_FAR;
        ToxicityGauge.drawBefore(frame.graphics(), frame.middle() + right, frame.bottom() - UP, !NeedsPart.isCrowded(frame.player()), frame.alpha());
    }
}
