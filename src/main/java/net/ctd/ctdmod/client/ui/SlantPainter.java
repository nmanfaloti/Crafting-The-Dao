package net.ctd.ctdmod.client.ui;



import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * Draws in a leaning bar, on the grid of the pixels. Places in it are parts of its size: across from where it is full, down from its top.
 *
 * @param lean     how far its ends lean, in pixels
 * @param mirrored whether it is full on the right side
 */
public record SlantPainter(GuiGraphics graphics, float x, float y, float width, float height, float lean, boolean mirrored) {
    private static final float SHADE = 0.35f;
    /** Where the light from above ends. */
    private static final float LIT = 0.55f;
    private static final float EDGE = 0.5f;
    /** What is not even that part of a pixel is not drawn. */
    private static final float LEAST = 0.2f;
    /** Shades across, between two colours. */
    private static final int STEPS = 12;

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
        if (right - left < LEAST) {
            return;
        }
        int leftAbove = mirrored ? toAbove : fromAbove, leftUnder = mirrored ? toUnder : fromUnder;
        int rightAbove = mirrored ? fromAbove : toAbove, rightUnder = mirrored ? fromUnder : toUnder;
        float y1 = y + height * top;
        float y2 = y + height * bottom;
        int first = start(y1, y2);
        int last = end(y1, y2);
        for (int row = first; row < last; row++) {
            float share = (row + 0.5f - first) / (last - first);
            float place = Mth.lerp(share, top, bottom);
            float aside = lean * (mirrored ? 1 - place : place);
            row(start(left + aside, right + aside), end(left + aside, right + aside), row,
                    FastColor.ARGB32.lerp(share, leftAbove, leftUnder), FastColor.ARGB32.lerp(share, rightAbove, rightUnder));
        }
    }

    /** The first pixel of what lies between two places: what is thinner than a pixel still takes one. */
    private static int start(float from, float to) {
        return to - from < 1 ? Mth.floor((from + to) / 2) : Math.round(from);
    }

    private static int end(float from, float to) {
        return to - from < 1 ? Mth.floor((from + to) / 2) + 1 : Math.round(to);
    }

    /** One line of pixels, that goes from a colour to another by steps. */
    private void row(int left, int right, int row, int from, int to) {
        int steps = from == to ? 1 : Math.min(STEPS, right - left);
        for (int i = 0; i < steps; i++) {
            graphics.fill(left + (right - left) * i / steps, row, left + (right - left) * (i + 1) / steps, row + 1,
                    steps == 1 ? from : FastColor.ARGB32.lerp((i + 0.5f) / steps, from, to));
        }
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
