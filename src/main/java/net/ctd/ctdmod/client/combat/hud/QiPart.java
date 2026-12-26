package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.hud.BladeText;
import net.ctd.ctdmod.client.hud.CultivationPanel;
import net.ctd.ctdmod.client.ui.SlantPainter;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;

/** The Qi of the player, facing their life. */
final class QiPart implements HudPart {
    private static final SlantPainter.Look QI = new SlantPainter.Look(0xFF4A96E8, 0xFFC4E8FF);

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
        BladeText.inside(frame.graphics(), place, new BladeText.Numbers(CultivationPanel.abreger(data.qi()), CultivationPanel.abreger(data.maxQi())), frame.alpha());
    }
}
