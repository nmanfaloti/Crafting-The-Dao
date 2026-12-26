package net.ctd.ctdmod.client.ui;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;

/**
 * Draws in a leaning bar. Places in it are parts of its size: across from where it is full, down from its top.
 *
 * @param lean     how far its ends lean, in pixels
 * @param mirrored whether it is full on the right side
 */
public record SlantPainter(GuiGraphics graphics, float x, float y, float width, float height, float lean, boolean mirrored) {
    private static final float SHADE = 0.35f;
    /** Where the light from above ends. */
    private static final float LIT = 0.55f;
    private static final float EDGE = 0.5f;

    /** @param light the colour of what is filled, at its upper edge */
    public record Look(int color, int light) {
    }

    public void slab(float from, float to, float top, float bottom, int above, int under) {
        slab(from, to, top, bottom, above, under, under, above);
    }

    /** The colours: at {@code from}, above then under; at {@code to}, under then above. */
    private void slab(float from, float to, float top, float bottom, int fromAbove, int fromUnder, int toUnder, int toAbove) {
        if (to <= from) {
            return;
        }
        float span = width - lean;
        float left = x + span * (mirrored ? 1 - to : from);
        float right = x + span * (mirrored ? 1 - from : to);
        float above = lean * (mirrored ? 1 - top : top);
        float under = lean * (mirrored ? 1 - bottom : bottom);
        float y1 = y + height * top;
        float y2 = y + height * bottom;
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = graphics.pose().last().pose();
        buffer.addVertex(pose, left + above, y1, 0).setColor(mirrored ? toAbove : fromAbove);
        buffer.addVertex(pose, left + under, y2, 0).setColor(mirrored ? toUnder : fromUnder);
        buffer.addVertex(pose, right + under, y2, 0).setColor(mirrored ? fromUnder : toUnder);
        buffer.addVertex(pose, right + above, y1, 0).setColor(mirrored ? fromAbove : toAbove);
    }

    /** Lit from above, darker under. */
    public void fill(float from, float to, Look look, float alpha) {
        int color = UiSkin.fade(look.color, alpha);
        slab(from, to, 0, LIT, UiSkin.fade(look.light, alpha), color);
        slab(from, to, LIT, 1, color, FastColor.ARGB32.lerp(SHADE, color, color & 0xFF000000));
    }

    /** A light that grows from one place to the other. */
    public void shine(float from, float to, int color) {
        int none = UiSkin.fade(color, 0);
        slab(from, to, 0, 1, none, none, color, color);
    }

    /** A thin line around. */
    public void frame(int color) {
        frame(color, EDGE);
    }

    /** @param thick in pixels; its ends are twice as thick */
    public void frame(int color, float thick) {
        float across = thick / (width - lean);
        float down = thick / height;
        slab(-across, 1 + across, -down, 0, color, color);
        slab(-across, 1 + across, 1, 1 + down, color, color);
        slab(-2 * across, 0, 0, 1, color, color);
        slab(1, 1 + 2 * across, 0, 1, color, color);
    }
}
