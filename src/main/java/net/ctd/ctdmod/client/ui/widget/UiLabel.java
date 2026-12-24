package net.ctd.ctdmod.client.ui.widget;

import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * A text, read from a supplier so that it can change every frame. With {@link #wrap} it breaks
 * into lines; with {@link #centered} it is centred in its width.
 */
public class UiLabel extends UiElement {
    private final Supplier<Component> text;
    private IntSupplier color = () -> UiTheme.TEXT;
    private int wrapWidth = -1;
    private boolean centered;
    private boolean shadow;
    private boolean title;
    private List<FormattedCharSequence> lines = List.of();

    public UiLabel(Supplier<Component> text) {
        this.text = text;
    }

    public static UiLabel of(Component text) {
        return new UiLabel(() -> text);
    }

    public static UiLabel of(Supplier<Component> text) {
        return new UiLabel(text);
    }

    public UiLabel color(int color) {
        this.color = () -> color;
        return this;
    }

    public UiLabel color(IntSupplier color) {
        this.color = color;
        return this;
    }

    /** Breaks the text into lines of at most {@code width} pixels; the label is always that wide. */
    public UiLabel wrap(int width) {
        this.wrapWidth = width;
        return this;
    }

    public UiLabel centered() {
        this.centered = true;
        return this;
    }

    /** Uses the font of the titles. */
    public UiLabel title() {
        this.title = true;
        return this;
    }

    /** Adds the vanilla shadow, for a text without a panel behind it. */
    public UiLabel shadow() {
        this.shadow = true;
        return this;
    }

    @Override
    public void measure(Font font) {
        Component current = title ? UiSkin.titre(text.get()) : UiSkin.texte(text.get());
        if (wrapWidth > 0) {
            lines = font.split(current, wrapWidth);
            width = wrapWidth;
        } else {
            lines = List.of(current.getVisualOrderText());
            width = font.width(current);
        }
        height = Math.max(1, lines.size()) * (UiTheme.LINE_HEIGHT + 1) - 1;
    }

    @Override
    public void render(UiContext context) {
        Font font = context.font();
        int lineY = y();
        for (FormattedCharSequence line : lines) {
            int lineX = centered ? x() + (width - font.width(line)) / 2 : x();
            context.graphics().drawString(font, line, lineX, lineY, color.getAsInt(), shadow);
            lineY += UiTheme.LINE_HEIGHT + 1;
        }
    }
}
