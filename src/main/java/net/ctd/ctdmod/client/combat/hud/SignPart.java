package net.ctd.ctdmod.client.combat.hud;

import java.util.Optional;

import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.combat.style.CombatStyles;

/** The sign of the style one fights in, between life and Qi, and its name. */
final class SignPart implements HudPart {
    static final int GROUND = 0xE60A0E26;
    private static final int LIGHT = 0xFF5A82E6;
    private static final int RADIUS = 14;
    private static final int UP = 45;
    private static final float SIDE = 18;

    @Override
    public void draw(Frame frame) {
        float x = frame.middle();
        float y = frame.bottom() - UP;
        float alpha = frame.alpha();
        Optional<String> style = CombatStyles.of(frame.player());
        RoundPainter painter = new RoundPainter(frame.graphics(), x, y);
        painter.disc(RADIUS, UiSkin.fade(GROUND, alpha), UiSkin.fade(GROUND, alpha));
        painter.band(RADIUS, RADIUS + 1, 0, 1, UiSkin.fade(UiTheme.BORDER, alpha), UiSkin.fade(UiTheme.BORDER, alpha));
        painter.finish();
        UiSkin.motif(frame.graphics(), UiSkin.Motif.GLOW, x, y, RADIUS * 2.4f, RADIUS * 2.4f, UiSkin.fade(LIGHT, 0.35f * alpha));
        Signs.draw(frame.graphics(), Signs.of(style), x, y, SIDE, UiSkin.fade(UiTheme.TEXT_TITLE, alpha));
        if (!frame.narrow() && style.isPresent()) {
            frame.write(UiSkin.titre(CombatStyles.title(style.get())), x - Frame.SIDE_FAR, frame.bottom() - Frame.LINE_TOP, UiTheme.TEXT_TITLE, false);
        }
    }
}
