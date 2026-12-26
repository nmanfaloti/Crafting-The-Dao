package net.ctd.ctdmod.client.guide;

import java.util.function.Consumer;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageRule;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLink;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/** Lays out a page of the guide, from top to bottom. */
public final class GuideWriter {
    private static final int SPACE_ABOVE_HEADING = 4;
    private static final int LINE_INDENT = 8;
    private static final int SPACE_ABOVE_LINK = 2;
    /** Of the strongest of the three colours of a text, out of 255. */
    private static final int MIN_BRIGHTNESS = 190;
    private static final Component LINE_START = Component.literal("•");

    private final UiContainer page;
    private final int width;
    private final Consumer<ResourceLocation> opener;

    /**
     * @param width  of the page, in pixels
     * @param opener opens another page, by its id
     */
    GuideWriter(UiContainer page, int width, Consumer<ResourceLocation> opener) {
        this.page = page;
        this.width = width;
        this.opener = opener;
    }

    /** A text of the guide itself. */
    static Component text(String key, Object... args) {
        return Component.translatable("guide.ctdmod." + key, args);
    }

    /** Name of a rune in its colour, made lighter if it is too dark to be read on the page. */
    static Component runeName(ResourceKey<FormationRune> key, FormationRune rune) {
        int color = rune.color().getValue();
        int brightest = Math.max(FastColor.ARGB32.red(color),
                Math.max(FastColor.ARGB32.green(color), FastColor.ARGB32.blue(color)));
        float missing = Math.max(0, MIN_BRIGHTNESS - brightest) / (float) (255 - brightest + 1);
        return rune.displayName(key).copy()
                .withColor(FastColor.ARGB32.lerp(missing, color, UiTheme.HIGHLIGHT) & 0xFFFFFF);
    }

    public void heading(Component heading) {
        heading(heading, UiTheme.TEXT_TITLE);
    }

    public void heading(Component heading, int color) {
        page.add(new UiSpacer(0, SPACE_ABOVE_HEADING), UiContainer.column(1,
                Page.title(heading).color(color).wrap(width), new PageRule(width, UiTheme.PANEL_BORDER)));
    }

    public void paragraph(Component text) {
        page.add(Page.note(text).wrap(width));
    }

    /** A remark, less visible than the rest. */
    public void hint(Component text) {
        page.add(Page.hint(text).wrap(width));
    }

    /** One line of a list. */
    public void line(Component text) {
        page.add(UiContainer.row(0, Page.note(LINE_START).color(UiTheme.BORDER).wrap(LINE_INDENT),
                Page.note(text).wrap(width - LINE_INDENT)));
    }

    /** A name that opens another page. */
    public void link(Component name, ResourceLocation target) {
        page.add(new UiSpacer(0, SPACE_ABOVE_LINK),
                new UiLink(Page.small(name), () -> opener.accept(target)).shadow().color(UiTheme.COLD_TEXT));
    }

    public void row(int gap, UiElement... elements) {
        page.add(UiContainer.row(gap, elements).align(UiContainer.Align.CENTER));
    }
}
