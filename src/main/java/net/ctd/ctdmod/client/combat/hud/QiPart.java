package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.hud.BladeText;
import net.ctd.ctdmod.client.hud.CultivationPanel;
import net.ctd.ctdmod.client.ui.SlantPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.ctd.ctdmod.data.ReserveQi;

/** The reserve of Qi of the player, facing their life. An empty bar before Qi Gathering opens it. */
final class QiPart implements HudPart {
    private static final SlantPainter.Look QI = new SlantPainter.Look(0xFF4A96E8, 0xFFC4E8FF);

    private static final SlantPainter.Look LACK = new SlantPainter.Look(0xFFD0281E, 0xFFFF7A60);
    /** The least that can be seen, however little it takes. */
    private static final float SEEN = 0.12f;

    private static final float SEALED = 0.5f;

    private final UiBlade blade = new UiBlade();

    @Override
    public void draw(Frame frame) {
        float max = ReserveQi.max(frame.player());
        if (max == 0) {
            // Not opened yet: the empty bar tells there is something to open
            blade.beam(frame.graphics(), frame.beam(true), 0, QI, 0, QI, SEALED * frame.alpha());
            return;
        }
        float left = ReserveQi.valeur(frame.player());
        UiBlade.Place place = frame.beam(true);
        blade.beam(frame.graphics(), place, left / max, QI, 0, QI, frame.alpha());
        String now = CultivationPanel.abreger(left);
        String most = CultivationPanel.abreger(max);
        BladeText.Numbers numbers = new BladeText.Numbers(now, most);
        if (QiShortage.isTold()) {
            lack(frame, place);
            numbers = new BladeText.Numbers(now, "/ " + CultivationPanel.abreger(QiShortage.needed() * max), UiTheme.DANGER_TEXT, most);
        }
        BladeText.under(frame.graphics(), place, numbers, frame.alpha());
    }

    /** In red, from the sign: how far the bar had to be filled. */
    private static void lack(Frame frame, UiBlade.Place place) {
        float light = QiShortage.light() * frame.alpha();
        SlantPainter painter = UiBlade.beamPainter(frame.graphics(), place);
        painter.frame(UiSkin.fade(UiTheme.DANGER_TEXT, light));
        painter.fill(0, Math.max(QiShortage.needed(), SEEN), LACK, light);
        frame.graphics().flush();
    }
}
