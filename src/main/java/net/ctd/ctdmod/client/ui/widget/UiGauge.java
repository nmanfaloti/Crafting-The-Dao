package net.ctd.ctdmod.client.ui.widget;

import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * A vertical gauge from 0 (bottom) to 1 (top), a thin rail made of coloured bands, with a glowing marker on the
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
    private static final int RAIL = 3;

    private IntSupplier markerColor = () -> UiTheme.HIGHLIGHT;

    public UiGauge(int width, int height, Supplier<List<Band>> bands, FloatSupplier marker) {
        this.bands = bands;
        this.marker = marker;
        size(width, height);
    }

    /** Colour of the marker, e.g. pulsing red on danger. */
    public UiGauge markerColor(IntSupplier color) {
        this.markerColor = color;
        return this;
    }

    /** Screen Y of a value of the gauge. */
    private int toY(float value) {
        return y() + 2 + Math.round((1f - Mth.clamp(value, 0f, 1f)) * (height - 4));
    }

    @Override
    public void render(UiContext context) {
        GuiGraphics graphics = context.graphics();
        int middle = x() + width / 2;
        int left = middle - RAIL / 2;
        for (Band band : bands.get()) {
            int top = toY(Math.max(band.from(), band.to()));
            int bottom = toY(Math.min(band.from(), band.to()));
            if (bottom > top) {
                graphics.fillGradient(left, top, left + RAIL, bottom, band.colorTop(), band.colorBottom());
            }
        }
        int markerY = toY(marker.get());
        int color = markerColor.getAsInt();
        UiSkin.lueur(graphics, middle, markerY, width + 4, width + 4, color);
        graphics.fill(x() + 2, markerY, x() + width - 1, markerY + 1, color);
    }
}
