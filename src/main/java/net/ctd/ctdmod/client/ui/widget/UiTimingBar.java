package net.ctd.ctdmod.client.ui.widget;

import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * A thin horizontal rail from 0 (left) to 1 (right) with glowing zones and a needle leaving a trail: strike, open or release when the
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
    /** Time the trail takes to catch up with the needle. */
    private static final float TRAIL_MS = 180f;

    private UiSkin.Motif needleSign = UiSkin.Motif.STAR;
    private float trail = -1;
    private long lastMillis;
    private IntSupplier needleColor = () -> UiTheme.HIGHLIGHT;

    public UiTimingBar(int width, int height, Supplier<List<Zone>> zones, FloatSupplier needle) {
        this.zones = zones;
        this.needle = needle;
        size(width, height);
    }

    public UiTimingBar needleSign(UiSkin.Motif sign) {
        this.needleSign = sign;
        return this;
    }

    public UiTimingBar needleColor(IntSupplier color) {
        this.needleColor = color;
        return this;
    }

    private int toX(float value) {
        return x() + 2 + Math.round(Mth.clamp(value, 0f, 1f) * (width - 4));
    }

    @Override
    public void render(UiContext context) {
        GuiGraphics graphics = context.graphics();
        int middle = y() + height / 2;
        UiSkin.aura(graphics, x(), middle, width, 3, UiTheme.RAIL);
        for (Zone zone : zones.get()) {
            int from = toX(zone.from());
            int to = toX(zone.to());
            if (to > from) {
                UiSkin.aura(graphics, from, middle, to - from, height, UiSkin.fade(zone.color(), 0.45f));
                graphics.fill(from, middle - 1, to, middle + 1, zone.color());
            }
        }
        float at = x() + 2 + Mth.clamp(needle.get(), 0f, 1f) * (width - 4);
        long now = Util.getMillis();
        trail = trail < 0 ? at : Mth.lerp(Math.min(1f, (now - lastMillis) / TRAIL_MS), trail, at);
        lastMillis = now;
        int color = needleColor.getAsInt();
        // The hairline tells exactly where the needle is, whatever the sign on it
        UiSkin.fil(graphics, at, y() - 2, at, y() + height + 2, 2, color);
        UiSkin.lueur(graphics, Math.round(at), middle, height + 10, height + 10, UiSkin.fade(color, 0.6f));
        UiSkin.filer(graphics, needleSign, trail, at, middle, height, color);
    }
}
