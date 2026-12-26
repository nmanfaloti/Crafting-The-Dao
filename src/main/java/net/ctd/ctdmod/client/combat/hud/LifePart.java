package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.hud.LifeBar;
import net.ctd.ctdmod.client.ui.widget.UiBlade;

/** The life of the player, on the left. */
final class LifePart implements HudPart {
    @Override
    public void draw(Frame frame) {
        float width = Frame.SIDE_FAR - Frame.SIDE_NEAR;
        LifeBar.draw(frame.graphics(), frame.player(), new UiBlade.Place(frame.middle() - Frame.SIDE_FAR, frame.bottom() - Frame.BAR_TOP, width, Frame.BAR_HEIGHT, false), frame.alpha());
    }
}
