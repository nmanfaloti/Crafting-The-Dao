package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The armour: a shield and its number, in the middle of the line of numbers under the bar of life. Nothing without any. */
public final class ArmorSign {
    private static final float SIDE = 7;
    /** Between the shield and its number. */
    private static final float APART = 1.5f;
    /** Between it and the numbers of the life. */
    private static final float CLEAR = 4;
    /** From the numbers of the life down to the middle of the shield. */
    private static final float MIDDLE = 3.5f;
    private static final int UNTINTED = 0xFFFFFFFF;

    private ArmorSign() {
    }

    public static void draw(GuiGraphics graphics, LocalPlayer player, UiBlade.Place place, BladeText.Numbers life, float alpha) {
        int armor = player.getArmorValue();
        if (armor <= 0 || alpha <= BladeText.READABLE) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        Component number = UiSkin.texte(Component.literal(Integer.toString(armor)));
        float width = SIDE + APART + font.width(number);
        // The most there can be is on the outer side, what there is next to the sign
        float least = BladeText.widthOfMost(life) + CLEAR;
        float most = place.width() - BladeText.widthOfNow(life) - CLEAR - width;
        float x = place.x() + Mth.clamp((place.width() - width) / 2, least, Math.max(least, most));
        float top = BladeText.topUnder(place);
        UiSkin.motif(graphics, UiSkin.Motif.SHIELD, x + SIDE / 2, top + MIDDLE, SIDE, SIDE, UiSkin.fade(UNTINTED, alpha));
        graphics.drawString(font, number.getVisualOrderText(), x + SIDE + APART, top, UiSkin.fade(UiTheme.TEXT, alpha), true);
    }
}
