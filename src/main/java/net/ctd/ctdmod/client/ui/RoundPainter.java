package net.ctd.ctdmod.client.ui;


import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * Draws round shapes of light around a point of the screen. Angles are in turns, clockwise from the right.
 *
 * @param centerX in pixels, as every distance
 */
public record RoundPainter(GuiGraphics graphics, float centerX, float centerY) {
    /** Shades between two colours. */
    private static final int STEPS = 6;
    private static final float THINNEST = 0.5f;

    public float x(float radius, float turn) {
        return centerX + radius * Mth.cos(turn * Mth.TWO_PI);
    }

    public float y(float radius, float turn) {
        return centerY + radius * Mth.sin(turn * Mth.TWO_PI);
    }

    /** Draws a part of a circle, with a halo fading on both sides. */
    public void arc(float radius, float width, float from, float to, int color) {
        band(radius - width * 2, radius - width / 2, from, to, UiSkin.fade(color, 0), UiSkin.fade(color, 0.35f));
        band(radius - width / 2, radius + width / 2, from, to, color, color);
        band(radius + width / 2, radius + width * 2, from, to, UiSkin.fade(color, 0.35f), UiSkin.fade(color, 0));
    }

    /** Draws a full disc, with a colour in the middle and another one at its edge. */
    public void disc(float radius, int middle, int edge) {
        band(0, radius, 0, 1, middle, edge);
    }

    /** Draws what is between two circles, from one angle to a larger one, on the grid of the pixels. */
    public void band(float inner, float outer, float from, float to, int innerColor, int outerColor) {
        if (to <= from || outer <= 0) {
            return;
        }
        // A line thinner than a pixel still takes one, but paler
        float width = outer - inner;
        float near = width < 1 ? (inner + outer - 1) / 2 : inner;
        float far = width < 1 ? near + 1 : outer;
        float strength = Math.min(1, Math.max(width, THINNEST));
        // The middle is a pixel or the corner of four: the circle is the same on every side
        float middleX = Math.round(centerX * 2) / 2f;
        float middleY = Math.round(centerY * 2) / 2f;
        boolean whole = to - from >= 1;
        int steps = innerColor == outerColor ? 1 : STEPS;
        int top = Mth.floor(middleY - far);
        int bottom = Mth.ceil(middleY + far);
        for (int y = top; y < bottom; y++) {
            float down = y + 0.5f - middleY;
            float reach = far * far - down * down;
            if (reach <= 0) {
                continue;
            }
            int left = Mth.floor(middleX - Mth.sqrt(reach));
            int right = Mth.ceil(middleX + Mth.sqrt(reach));
            int start = left;
            int step = -1;
            for (int x = left; x <= right; x++) {
                int now = x == right ? -1 : step(x + 0.5f - middleX, down, near, far, whole, from, to, steps);
                if (now != step) {
                    if (step >= 0) {
                        int color = steps == 1 ? innerColor : FastColor.ARGB32.lerp((step + 0.5f) / steps, innerColor, outerColor);
                        graphics.fill(start, y, x, y + 1, UiSkin.fade(color, strength));
                    }
                    start = x;
                    step = now;
                }
            }
        }
    }

    /** Which shade a pixel takes from the inner circle to the outer one, or -1 outside. */
    private static int step(float across, float down, float near, float far, boolean whole, float from, float to, int steps) {
        float distance = Mth.sqrt(across * across + down * down);
        if (distance < near || distance >= far) {
            return -1;
        }
        if (!whole) {
            float turn = (float) (Math.atan2(down, across) / Mth.TWO_PI) - from;
            if (turn - Mth.floor(turn) >= to - from) {
                return -1;
            }
        }
        return Math.min(steps - 1, (int) ((distance - near) / (far - near) * steps));
    }

    /** To call before drawing pictures over the shapes, and at the end: they are otherwise drawn later. */
    public void finish() {
        graphics.flush();
    }
}
