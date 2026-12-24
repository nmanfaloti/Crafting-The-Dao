package net.ctd.ctdmod.client.minigame.formation;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Draws round shapes of light around a point of the screen. Angles are in turns, clockwise from the right.
 *
 * @param centerX in pixels, as every distance
 */
record SealPainter(GuiGraphics graphics, float centerX, float centerY) {
    /** Pieces of a whole circle. */
    private static final int SEGMENTS = 120;

    float x(float radius, float turn) {
        return centerX + radius * Mth.cos(turn * Mth.TWO_PI);
    }

    float y(float radius, float turn) {
        return centerY + radius * Mth.sin(turn * Mth.TWO_PI);
    }

    /** Draws a part of a circle, with a halo fading on both sides. */
    void arc(float radius, float width, float from, float to, int color) {
        band(radius - width * 2, radius - width / 2, from, to, UiSkin.fade(color, 0), UiSkin.fade(color, 0.35f));
        band(radius - width / 2, radius + width / 2, from, to, color, color);
        band(radius + width / 2, radius + width * 2, from, to, UiSkin.fade(color, 0.35f), UiSkin.fade(color, 0));
    }

    /** Draws a full disc, with a colour in the middle and another one at its edge. */
    void disc(float radius, int middle, int edge) {
        band(0, radius, 0, 1, middle, edge);
    }

    /** Draws what is between two circles, from one angle to a larger one. */
    void band(float inner, float outer, float from, float to, int innerColor, int outerColor) {
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = graphics.pose().last().pose();
        int pieces = Math.max(1, Mth.ceil((to - from) * SEGMENTS));
        for (int i = 0; i < pieces; i++) {
            float start = Mth.lerp((float) i / pieces, from, to);
            float end = Mth.lerp((float) (i + 1) / pieces, from, to);
            buffer.addVertex(pose, x(inner, start), y(inner, start), 0).setColor(innerColor);
            buffer.addVertex(pose, x(inner, end), y(inner, end), 0).setColor(innerColor);
            buffer.addVertex(pose, x(outer, end), y(outer, end), 0).setColor(outerColor);
            buffer.addVertex(pose, x(outer, start), y(outer, start), 0).setColor(outerColor);
        }
    }

    /** To call before drawing pictures over the shapes, and at the end: they are otherwise drawn later. */
    void finish() {
        graphics.flush();
    }
}
