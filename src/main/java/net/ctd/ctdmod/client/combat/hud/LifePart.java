package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.hud.ArmorSign;
import net.ctd.ctdmod.client.hud.BladeText;
import net.ctd.ctdmod.client.hud.LifeBar;
import net.ctd.ctdmod.client.ui.widget.UiBlade;

/** The life of the player and their armour, on the left. */
final class LifePart implements HudPart {
    @Override
    public void draw(Frame frame) {
        UiBlade.Place place = frame.beam(false);
        LifeBar.beam(frame.graphics(), frame.player(), place, frame.alpha());
        BladeText.Numbers numbers = LifeBar.numbers(frame.player());
        BladeText.under(frame.graphics(), place, numbers, frame.alpha());
        ArmorSign.draw(frame.graphics(), frame.player(), place, numbers, frame.alpha());
    }
}
