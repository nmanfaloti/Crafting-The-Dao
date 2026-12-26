package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.hud.BladeText;
import net.ctd.ctdmod.client.hud.LifeBar;
import net.ctd.ctdmod.client.ui.widget.UiBlade;

/** The life of the player, on the left. */
final class LifePart implements HudPart {
    @Override
    public void draw(Frame frame) {
        float width = Frame.SIDE_FAR - Frame.SIDE_NEAR;
        UiBlade.Place place = new UiBlade.Place(frame.middle() - Frame.SIDE_FAR, frame.bottom() - Frame.BAR_TOP, width, Frame.BAR_HEIGHT, false);
        LifeBar.draw(frame.graphics(), frame.player(), place, frame.alpha());
        BladeText.inside(frame.graphics(), place, LifeBar.numbers(frame.player()), frame.alpha());
    }
}
