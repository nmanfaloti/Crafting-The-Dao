package net.ctd.ctdmod.client.ui.widget;

import java.util.List;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * A horizontal bar from 0 (left) to 1 (right) with coloured zones and a needle: strike, open or release when the
 * needle crosses the right zone (forge hammer, opening of a cauldron...). Later zones are drawn over earlier ones.
 */
public class UiTimingBar extends UiElement {
    /** A coloured part of the bar. */
    public record Zone(float from, float to, int color) {
        /** A zone around its middle. */
        public static Zone around(float center, float width, int color) {
            return new Zone(center - width / 2, center + width / 2, color);
        }
    }

    private final Supplier<List<Zone>> zones;
    private final FloatSupplier needle;

    public UiTimingBar(int width, int height, Supplier<List<Zone>> zones, FloatSupplier needle) {
        this.zones = zones;
        this.needle = needle;
        size(width, height);
    }

    private int toX(float value) {
        return x() + 2 + Math.round(Mth.clamp(value, 0f, 1f) * (width - 4));
    }

    @Override
    public void render(UiContext context) {
        GuiGraphics graphics = context.graphics();
        int top = y() + 3;
        int bottom = y() + height - 3;
        graphics.fill(x(), top, x() + width, bottom, UiTheme.BORDER);
        graphics.fill(x() + 1, top + 1, x() + width - 1, bottom - 1, UiTheme.FRAME);
        for (Zone zone : zones.get()) {
            graphics.fillGradient(toX(zone.from()), top + 2, toX(zone.to()), bottom - 2, zone.color(), UiTheme.darken(zone.color()));
        }
        int at = toX(needle.get());
        graphics.fill(at - 1, y(), at + 1, y() + height, UiTheme.HIGHLIGHT);
    }
}
