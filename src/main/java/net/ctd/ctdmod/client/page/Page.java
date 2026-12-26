package net.ctd.ctdmod.client.page;

import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.ctd.ctdmod.mixin.FontAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/**
 * What the pages without a frame are made of, so that they all look like the page of the styles: the night over the
 * world, golden titles with a thin line under them, and small texts.
 */
public final class Page {
    /** Kept free around a page. */
    public static final int MARGIN = 16;
    public static final int BUTTON_HEIGHT = 15;
    /** Height of a {@link #heading}. */
    public static final int HEADING_HEIGHT = 17;
    /** What is off or cannot be done. */
    public static final int OFF = 0xFF8C8471;
    /** The night over the world behind, above and below. */
    private static final int NIGHT_ABOVE = 0xC0101A3C;
    private static final int NIGHT_BELOW = 0xD0060A18;
    private static final int RULE_GAP = 3;
    private static final int SECTION_GAP = 4;
    private static final String CUT = "…";

    private Page() {
    }

    /** Covers the world behind a page, to call after the blur. */
    public static void night(GuiGraphics graphics, int width, int height) {
        graphics.fillGradient(0, 0, width, height, NIGHT_ABOVE, NIGHT_BELOW);
    }

    /** The same, but clearer and clearer down to a height, for what must stay visible under it. */
    public static void fadingNight(GuiGraphics graphics, int width, int height) {
        graphics.fillGradient(0, 0, width, height, NIGHT_ABOVE, FastColor.ARGB32.color(0, NIGHT_BELOW));
    }

    // TEXTS

    /** A text in the small letters of the pages, also in an element with a font of its own. */
    public static Component small(Component text) {
        return Component.empty().append(UiSkin.noteDePage(text));
    }

    public static UiLabel note(Component text) {
        return UiLabel.of(small(text)).shadow();
    }

    /** One that may change. */
    public static UiLabel note(Supplier<Component> text) {
        return UiLabel.of(small(text)).shadow();
    }

    public static UiLabel hint(Component text) {
        return note(text).color(UiTheme.TEXT_HINT);
    }

    public static UiLabel title(Component text) {
        return UiLabel.of(text).title().shadow().color(UiTheme.TEXT_TITLE);
    }

    public static UiLabel bigTitle(Component text) {
        return UiLabel.of(text).heading().shadow().color(UiTheme.TEXT_TITLE);
    }

    /** Only makes the text again when it changes. */
    public static Supplier<Component> small(Supplier<Component> source) {
        return new Supplier<>() {
            private Component read;
            private Component made;

            @Override
            public Component get() {
                Component now = source.get();
                if (!now.equals(read)) {
                    read = now;
                    made = small(now);
                }
                return made;
            }
        };
    }

    /** A text cut where its small letters would go out of a width. */
    public static Component fit(Font font, Component text, int width) {
        return fit(font, text, width, UiSkin::noteDePage);
    }

    /** @param look the letters it will have, which it does not have yet */
    public static Component fit(Font font, Component text, int width, UnaryOperator<Component> look) {
        if (font.width(look.apply(text)) <= width) {
            return text;
        }
        String whole = text.getString();
        int end = whole.length();
        while (end > 0 && font.width(look.apply(Component.literal(whole.substring(0, end) + CUT))) > width) {
            end--;
        }
        return Component.literal(whole.substring(0, end) + CUT).withStyle(text.getStyle());
    }

    // PARTS OF A PAGE

    /** The name of a page or of a big part of it, with its line. */
    public static UiElement heading(Component text, int width) {
        return heading(bigTitle(text), width);
    }

    /** The same with something else than a text over the line. */
    public static UiElement heading(UiElement title, int width) {
        return UiContainer.column(RULE_GAP, title, new PageRule(width, UiTheme.BORDER_FAINT));
    }

    /** A smaller part of a page, with its title. */
    public static UiElement section(Component title, int width, UiElement content) {
        return UiContainer.column(SECTION_GAP, UiContainer.column(1, title(title),
                new PageRule(width, UiTheme.PANEL_BORDER)), content);
    }

    public static UiButton button(int width, Component label, Runnable action) {
        return new UiButton(width, BUTTON_HEIGHT, small(label), action);
    }

    public static UiButton button(int width, Supplier<Component> label, Runnable action) {
        return new UiButton(width, BUTTON_HEIGHT, small(label), action);
    }

    /** What is written in it has the small letters too. The screen must be given its box. */
    public static UiTextField field(Font font, int width, Component hint, int maxLength) {
        ResourceLocation letters = UiSkin.noteDePage(Component.empty()).getStyle().getFont();
        FontAccessor fonts = (FontAccessor) font;
        return new UiTextField(new Font(id -> fonts.ctdmod$fontSet(id.equals(Style.DEFAULT_FONT) ? letters : id), false),
                width, BUTTON_HEIGHT, hint, maxLength);
    }
}
