package net.ctd.ctdmod.client.ui.widget;

import net.ctd.ctdmod.client.ui.SlantPainter;
import net.ctd.ctdmod.client.ui.SlantPainter.Look;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** A slanted bar. What was just lost stays pale for a moment, then drains. One for each thing it measures: it remembers what it showed. */
public final class UiBlade {
    public static final int EMPTY = 0xD00C0C1A;
    private static final int LOST = 0xFFFFE2AA;
    /** How far the ends lean, for a height of 1. */
    private static final float LEAN = 0.8f;
    /** The end of what is filled is lighter, over this part of the bar. */
    private static final float TIP = 0.1f;
    private static final float TIP_LIGHT = 0.8f;
    /** How long what was lost stays, and how long it then takes to drain by two thirds. */
    private static final int STAYS_MS = 350;
    private static final float DRAINS_MS = 220;

    /** @param mirrored whether it is full on the right side */
    public record Place(float x, float y, float width, float height, boolean mirrored) {
    }

    private float shown = -1;
    private float pale;
    private long lostAt;
    private long last;

    public void draw(GuiGraphics graphics, Place place, float share, Look look, float alpha) {
        draw(graphics, place, share, look, 0, look, alpha);
    }

    /** @param more what lies after the first part, of another look: both are parts of the whole, 0 to 1 */
    public void draw(GuiGraphics graphics, Place place, float share, Look look, float more, Look moreLook, float alpha) {
        float first = Mth.clamp(share, 0, 1);
        float all = Mth.clamp(share + more, 0, 1);
        follow(all);
        SlantPainter painter = painter(graphics, place);
        painter.frame(UiSkin.fade(UiTheme.BORDER, alpha));
        painter.slab(0, 1, 0, 1, UiSkin.fade(EMPTY, alpha), UiSkin.fade(EMPTY, alpha));
        painter.slab(all, Math.max(all, pale), 0, 1, UiSkin.fade(LOST, alpha), UiSkin.fade(LOST, alpha));
        painter.fill(0, first, look, alpha);
        painter.fill(first, all, moreLook, alpha);
        if (all < 1) {
            painter.shine(Math.max(0, all - TIP), all, UiSkin.fade((more > 0 ? moreLook : look).light(), TIP_LIGHT * alpha));
        }
        // what follows is drawn at once, over these
        graphics.flush();
    }

    /** To draw something more in that bar. */
    public static SlantPainter painter(GuiGraphics graphics, Place place) {
        return new SlantPainter(graphics, place.x, place.y, place.width, place.height, LEAN * place.height, place.mirrored);
    }

    private void follow(float share) {
        long now = Util.getMillis();
        if (shown < 0) {
            pale = share;
        } else if (share < shown) {
            lostAt = now;
        }
        if (now - lostAt > STAYS_MS) {
            pale = share + (pale - share) * (float) Math.exp((last - now) / DRAINS_MS);
        }
        pale = Math.max(pale, share);
        shown = share;
        last = now;
    }
}
