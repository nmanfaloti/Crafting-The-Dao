package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The numbers written in a bar, where it is full. */
public final class BladeText {
    private static final int INSIDE = 9;
    /** Height of the numbers in the font of the mod. */
    private static final int TEXT_HEIGHT = 8;
    /** Under this opacity the game draws a text opaque. */
    private static final float READABLE = 0.05f;

    private BladeText() {
    }

    public static void write(GuiGraphics graphics, UiBlade.Place place, String text, int color, float alpha) {
        if (alpha > READABLE) {
            Font font = Minecraft.getInstance().font;
            Component shown = UiSkin.texte(Component.literal(text));
            float x = place.mirrored() ? place.x() + place.width() - INSIDE - font.width(shown) : place.x() + INSIDE;
            graphics.drawString(font, shown.getVisualOrderText(), x, place.y() + (place.height() - TEXT_HEIGHT) / 2, UiSkin.fade(color, alpha), true);
        }
    }
}
