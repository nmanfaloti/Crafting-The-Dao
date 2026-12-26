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

/** The armour: a shield and its number, in the middle of the line of numbers over the bar of life. Nothing without any. */
final class ArmorSign {
    private static final float SIDE = 7;
    /** Between the shield and its number. */
    private static final float APART = 1.5f;
    /** Between it and the numbers of the life. */
    private static final float CLEAR = 4;
    /** From the bar up to the middle of the shield. */
    private static final float UP = 4.25f;
    private static final float NUMBER_UP = 8;
    private static final int UNTINTED = 0xFFFFFFFF;

    private ArmorSign() {
    }

    static void draw(GuiGraphics graphics, LocalPlayer player, UiBlade.Place place, BladeText.Numbers life) {
        int armor = player.getArmorValue();
        if (armor <= 0) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        Component number = UiSkin.nombreMoyen(Component.literal(Integer.toString(armor)));
        float width = SIDE + APART + font.width(number);
        float least = BladeText.widthOfNow(life) + CLEAR;
        float most = place.width() - BladeText.widthOfMost(life) - CLEAR - width;
        float x = place.x() + Mth.clamp((place.width() - width) / 2, least, Math.max(least, most));
        UiSkin.motif(graphics, UiSkin.Motif.SHIELD, x + SIDE / 2, place.y() - UP, SIDE, SIDE, UNTINTED);
        graphics.drawString(font, number.getVisualOrderText(), x + SIDE + APART, place.y() - NUMBER_UP, UiTheme.TEXT, true);
    }
}
