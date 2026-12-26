package net.ctd.ctdmod.client.ui.widget;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** A slanted bar. What was just lost stays pale for a moment, then drains. One for each thing it measures: it remembers what it showed. */
public final class UiBlade {
    private static final int EMPTY = 0xD00C0C1A;
    private static final int LOST = 0xFFFFE2AA;
    private static final float SHADE = 0.35f;
    /** How far the ends lean, for a height of 1. */
    private static final float LEAN = 0.8f;
    private static final float EDGE = 0.5f;
    /** How long what was lost stays, and how long it then takes to drain by two thirds. */
    private static final int STAYS_MS = 350;
    private static final float DRAINS_MS = 220;
    private static final float GLOW = 2.6f;

    /** @param light the colour of its upper edge */
    public record Look(int color, int light) {
    }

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
        frame(graphics, place, UiSkin.fade(UiTheme.BORDER, alpha));
        slab(graphics, place, 0, 1, 0, 1, UiSkin.fade(EMPTY, alpha), UiSkin.fade(EMPTY, alpha));
        slab(graphics, place, all, Math.max(all, pale), 0, 1, UiSkin.fade(LOST, alpha), UiSkin.fade(LOST, alpha));
        fill(graphics, place, 0, first, look, alpha);
        fill(graphics, place, first, all, moreLook, alpha);
        // what follows is drawn at once, over these
        graphics.flush();
        if (all > 0 && all < 1) {
            float tip = place.mirrored ? 1 - all : all;
            float lean = LEAN * place.height;
            float x = place.x + (place.width - lean) * tip + lean / 2;
            float side = GLOW * place.height;
            UiSkin.motif(graphics, UiSkin.Motif.GLOW, x, place.y + place.height / 2, side, side, UiSkin.fade(look.light, 0.5f * alpha));
        }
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

    /** Lit from above, darker under. */
    private static void fill(GuiGraphics graphics, Place place, float from, float to, Look look, float alpha) {
        int color = UiSkin.fade(look.color, alpha);
        slab(graphics, place, from, to, 0, 0.55f, UiSkin.fade(look.light, alpha), color);
        slab(graphics, place, from, to, 0.55f, 1, color, FastColor.ARGB32.lerp(SHADE, color, color & 0xFF000000));
    }

    private static void frame(GuiGraphics graphics, Place place, int color) {
        float across = EDGE / place.width;
        float down = EDGE / place.height;
        slab(graphics, place, -across, 1 + across, -down, 0, color, color);
        slab(graphics, place, -across, 1 + across, 1, 1 + down, color, color);
        slab(graphics, place, -2 * across, 0, 0, 1, color, color);
        slab(graphics, place, 1, 1 + 2 * across, 0, 1, color, color);
    }

    /** A slice of the bar, both ways as parts of the whole. */
    private static void slab(GuiGraphics graphics, Place place, float from, float to, float top, float bottom, int above, int under) {
        if (to <= from) {
            return;
        }
        float lean = LEAN * place.height;
        float span = place.width - lean;
        float left = place.x + span * (place.mirrored ? 1 - to : from);
        float right = place.x + span * (place.mirrored ? 1 - from : to);
        float topLean = lean * (place.mirrored ? 1 - top : top);
        float bottomLean = lean * (place.mirrored ? 1 - bottom : bottom);
        float y1 = place.y + place.height * top;
        float y2 = place.y + place.height * bottom;
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = graphics.pose().last().pose();
        buffer.addVertex(pose, left + topLean, y1, 0).setColor(above);
        buffer.addVertex(pose, left + bottomLean, y2, 0).setColor(under);
        buffer.addVertex(pose, right + bottomLean, y2, 0).setColor(under);
        buffer.addVertex(pose, right + topLean, y1, 0).setColor(above);
    }
}
