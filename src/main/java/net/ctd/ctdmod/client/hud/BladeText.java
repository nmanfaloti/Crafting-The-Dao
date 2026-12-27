package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The numbers of a bar: what there is, large, on its full side; the most there can be, small, at its other end. */
public final class BladeText {
    /** The game puts the foot of the letters there under the place it is given, whatever their size. */
    private static final int FOOT = 7;
    /** Height of the large numbers. */
    private static final float TALL = 6;
    private static final float INSIDE = 8;
    private static final float APART = 2;
    private static final float UNDER = 2.5f;
    /** Under this opacity the game draws a text opaque. */
    private static final float READABLE = 0.05f;

    /** @param beside what is said next to it for a while, or nothing */
    public record Numbers(String now, String beside, int besideColor, String most) {
        public Numbers(String now, String most) {
            this(now, "", 0, most);
        }
    }

    private BladeText() {
    }

    public static void inside(GuiGraphics graphics, UiBlade.Place place, Numbers numbers, float alpha) {
        write(graphics, place, numbers, INSIDE, place.y() + (place.height() + TALL) / 2, UiTheme.TEXT, alpha);
    }

    public static void above(GuiGraphics graphics, UiBlade.Place place, Numbers numbers, float alpha) {
        write(graphics, place, numbers, 0, place.y() - 1, UiTheme.TEXT_HINT, alpha);
    }

    public static void under(GuiGraphics graphics, UiBlade.Place place, Numbers numbers, float alpha) {
        write(graphics, place, numbers, 0, place.y() + place.height() + UNDER + TALL, UiTheme.TEXT_HINT, alpha);
    }

    /** What the large number and what is beside it take. */
    static float widthOfNow(Numbers numbers) {
        float now = width(UiSkin.nombre(Component.literal(numbers.now)));
        return numbers.beside.isEmpty() ? now : now + APART + width(UiSkin.petitNombre(Component.literal(numbers.beside)));
    }

    static float widthOfMost(Numbers numbers) {
        return width(UiSkin.petitNombre(Component.literal(numbers.most)));
    }

    private static void write(GuiGraphics graphics, UiBlade.Place place, Numbers numbers, float from, float foot, int most, float alpha) {
        if (alpha <= READABLE) {
            return;
        }
        Component now = UiSkin.nombre(Component.literal(numbers.now));
        put(graphics, now, place, from, foot, UiSkin.fade(UiTheme.TEXT, alpha), place.mirrored());
        if (!numbers.beside.isEmpty()) {
            put(graphics, UiSkin.petitNombre(Component.literal(numbers.beside)), place, from + width(now) + APART, foot, UiSkin.fade(numbers.besideColor, alpha), place.mirrored());
        }
        put(graphics, UiSkin.petitNombre(Component.literal(numbers.most)), place, from, foot, UiSkin.fade(most, alpha), !place.mirrored());
    }

    /** @param right whether {@code from} is counted from the right end */
    private static void put(GuiGraphics graphics, Component text, UiBlade.Place place, float from, float foot, int color, boolean right) {
        float x = right ? place.x() + place.width() - from - width(text) : place.x() + from;
        graphics.drawString(font(), text.getVisualOrderText(), x, foot - FOOT, color, true);
    }

    private static int width(Component text) {
        return font().width(text);
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }
}
