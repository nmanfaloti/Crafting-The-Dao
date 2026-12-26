package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.hud.BladeText;
import net.ctd.ctdmod.client.hud.CultivationPanel;
import net.ctd.ctdmod.client.ui.SlantPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;

/** The Qi of the player, facing their life. */
final class QiPart implements HudPart {
    private static final SlantPainter.Look QI = new SlantPainter.Look(0xFF4A96E8, 0xFFC4E8FF);

    private static final SlantPainter.Look LACK = new SlantPainter.Look(0xFFD0281E, 0xFFFF7A60);
    /** The least that can be seen, however little it takes. */
    private static final float SEEN = 0.12f;

    private final UiBlade blade = new UiBlade();

    @Override
    public void draw(Frame frame) {
        CultivationData data = frame.player().getData(CTDAttachments.CULTIVATION);
        float share = data.maxQi() > 0 ? data.qi() / data.maxQi() : 0;
        float x = frame.middle() + Frame.SIDE_NEAR;
        float y = frame.bottom() - Frame.BAR_TOP;
        float width = Frame.SIDE_FAR - Frame.SIDE_NEAR;
        UiBlade.Place place = new UiBlade.Place(x, y, width, Frame.BAR_HEIGHT, true);
        blade.draw(frame.graphics(), place, share, QI, frame.alpha());
        String now = CultivationPanel.abreger(data.qi());
        String most = CultivationPanel.abreger(data.maxQi());
        BladeText.Numbers numbers = new BladeText.Numbers(now, most);
        if (QiShortage.isTold()) {
            lack(frame, place);
            numbers = new BladeText.Numbers(now, "/ " + CultivationPanel.abreger(QiShortage.needed() * data.maxQi()), UiTheme.DANGER_TEXT, most);
        }
        BladeText.inside(frame.graphics(), place, numbers, frame.alpha());
    }

    /** In red, from the full side: how far the bar had to be filled. */
    private static void lack(Frame frame, UiBlade.Place place) {
        float light = QiShortage.light() * frame.alpha();
        SlantPainter painter = UiBlade.painter(frame.graphics(), place);
        painter.frame(UiSkin.fade(UiTheme.DANGER_TEXT, light));
        painter.fill(0, Math.max(QiShortage.needed(), SEEN), LACK, light);
        frame.graphics().flush();
    }
}
