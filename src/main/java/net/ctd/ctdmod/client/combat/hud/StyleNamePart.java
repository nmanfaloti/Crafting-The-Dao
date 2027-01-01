package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The name of the style, over the life. A long one is written smaller, to end before the sign. */
final class StyleNamePart implements HudPart {
    private static final int NAME_GAP = 5;

    @Override
    public void draw(Frame frame) {
        if (!frame.narrow()) {
            CombatStyles.of(frame.player()).ifPresent(style -> name(frame, CombatStyles.title(style)));
        }
    }

    private static void name(Frame frame, Component style) {
        float room = Frame.SIDE_FAR - SignPart.RING - NAME_GAP;
        float scale = UiSkin.echelleNette(Math.min(1, room / Minecraft.getInstance().font.width(UiSkin.texte(style))));
        GuiGraphics graphics = frame.graphics();
        graphics.pose().pushPose();
        graphics.pose().translate(frame.middle() - Frame.SIDE_FAR, frame.bottom() - Frame.LINE_TOP + (1 - scale) * UiTheme.LINE_HEIGHT, 0);
        UiSkin.avecEchelle(graphics, scale, () -> frame.write(UiSkin.texte(style), 0, 0, UiTheme.TEXT_TITLE));
        graphics.pose().popPose();
    }
}
