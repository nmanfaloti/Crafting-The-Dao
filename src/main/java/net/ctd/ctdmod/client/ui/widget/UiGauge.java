package net.ctd.ctdmod.client.ui.widget;

import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * A vertical gauge from 0 (bottom) to 1 (top), made of coloured bands, with a marker showing the
 * current value. Bands can move every frame: a temperature with a moving target zone, a Qi meter
 * with thresholds, a forge heat window...
 */
public class UiGauge extends UiElement {
    /** A coloured band between two values, with a vertical gradient from top to bottom. */
    public record Band(float from, float to, int colorTop, int colorBottom) {
        public static Band solid(float from, float to, int color) {
            return new Band(from, to, color, color);
        }
    }

    private final Supplier<List<Band>> bands;
    private final FloatSupplier marker;
    private IntSupplier borderColor = () -> UiTheme.BORDER;

    public UiGauge(int width, int height, Supplier<List<Band>> bands, FloatSupplier marker) {
        this.bands = bands;
        this.marker = marker;
        // Room for the marker arrow on the right
        size(width + 8, height);
    }

    /** Colour of the frame, e.g. flashing red on danger. */
    public UiGauge borderColor(IntSupplier color) {
        this.borderColor = color;
        return this;
    }

    private int barWidth() {
        return width - 8;
    }

    /** Screen Y of a value of the gauge. */
    private int toY(float value) {
        return y() + 2 + Math.round((1f - Mth.clamp(value, 0f, 1f)) * (height - 4));
    }

    @Override
    public void render(UiContext context) {
        GuiGraphics graphics = context.graphics();
        int x = x();
        int bar = barWidth();
        graphics.fill(x, y(), x + bar, y() + height, borderColor.getAsInt());
        graphics.fill(x + 1, y() + 1, x + bar - 1, y() + height - 1, UiTheme.FRAME);

        for (Band band : bands.get()) {
            int top = toY(Math.max(band.from(), band.to()));
            int bottom = toY(Math.min(band.from(), band.to()));
            if (bottom > top) {
                graphics.fillGradient(x + 2, top, x + bar - 2, bottom, band.colorTop(), band.colorBottom());
            }
        }

        int markerY = toY(marker.get());
        graphics.fill(x - 2, markerY - 1, x + bar + 2, markerY + 1, UiTheme.HIGHLIGHT);
        graphics.drawString(context.font(), "◀", x + bar + 2, markerY - 4, UiTheme.HIGHLIGHT, false);
    }
}
