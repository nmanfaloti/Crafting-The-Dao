package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.hud.CultivationPanel;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.minecraft.network.chat.Component;

/** The Qi of the player, facing their life. */
final class QiPart implements HudPart {
    private static final UiBlade.Look QI = new UiBlade.Look(0xFF4A96E8, 0xFFC4E8FF);
    private static final int INSIDE = 9;

    private final UiBlade blade = new UiBlade();

    @Override
    public void draw(Frame frame) {
        CultivationData data = frame.player().getData(CTDAttachments.CULTIVATION);
        float share = data.maxQi() > 0 ? data.qi() / data.maxQi() : 0;
        float x = frame.middle() + Frame.SIDE_NEAR;
        float y = frame.bottom() - Frame.BAR_TOP;
        float width = Frame.SIDE_FAR - Frame.SIDE_NEAR;
        blade.draw(frame.graphics(), new UiBlade.Place(x, y, width, Frame.BAR_HEIGHT, true), share, QI, frame.alpha());
        Component text = Component.literal(CultivationPanel.abreger(data.qi()) + " / " + CultivationPanel.abreger(data.maxQi()));
        frame.write(UiSkin.texte(text), x + width - INSIDE, y + 1, UiTheme.HIGHLIGHT, true);
    }
}
