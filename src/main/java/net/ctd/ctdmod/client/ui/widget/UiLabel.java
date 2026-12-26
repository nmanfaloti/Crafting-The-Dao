package net.ctd.ctdmod.client.ui.widget;

import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import javax.annotation.Nullable;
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
    /** A font, the height of its lines and how far down they start, so that big letters stay inside the label. */
    private enum Look {
        TEXT(UiSkin::texte, UiTheme.LINE_HEIGHT, 0),
        TITLE(UiSkin::titre, UiTheme.LINE_HEIGHT, 0),
        HEADING(UiSkin::grandTitre, 13, 3);

        private final UnaryOperator<Component> font;
        private final int lineHeight;
        private final int top;

        Look(UnaryOperator<Component> font, int lineHeight, int top) {
            this.font = font;
            this.lineHeight = lineHeight;
            this.top = top;
        }
    }

    private final Supplier<Component> text;
    private IntSupplier color = () -> UiTheme.TEXT;
    private int wrapWidth = -1;
    private boolean centered;
    private boolean shadow;
    private Look look = Look.TEXT;
    private List<FormattedCharSequence> lines = List.of();
    /** The text cut into {@link #lines}. Most never change. */
    @Nullable
    private Component measured;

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
        this.look = Look.TITLE;
        return this;
    }

    /** Uses the font of the titles, bigger. */
    public UiLabel heading() {
        this.look = Look.HEADING;
        return this;
    }

    /** Adds the vanilla shadow, for a text without a panel behind it. */
    public UiLabel shadow() {
        this.shadow = true;
        return this;
    }

    @Override
    public void measure(Font font) {
        Component wanted = text.get();
        if (wanted == measured || wanted.equals(measured)) {
            return;
        }
        measured = wanted;
        Component current = look.font.apply(wanted);
        if (wrapWidth > 0) {
            lines = font.split(current, wrapWidth);
            width = wrapWidth;
        } else {
            lines = List.of(current.getVisualOrderText());
            width = font.width(current);
        }
        height = Math.max(1, lines.size()) * (look.lineHeight + 1) - 1;
    }

    @Override
    public void render(UiContext context) {
        Font font = context.font();
        int lineY = y() + look.top;
        for (FormattedCharSequence line : lines) {
            int lineX = centered ? x() + (width - font.width(line)) / 2 : x();
            context.graphics().drawString(font, line, lineX, lineY, color.getAsInt(), shadow);
            lineY += look.lineHeight + 1;
        }
    }
}
