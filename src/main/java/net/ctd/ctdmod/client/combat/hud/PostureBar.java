package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.ui.SlantPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FastColor;

/** A posture as a bar that closes on its middle as it wears out. */
final class PostureBar {
    private static final int BACK = 0x90100C08;
    private static final int FULL = 0xFFE8D9A8;
    private static final int LOW = 0xFFD9542E;
    private static final int BROKEN = 0xFFFF3020;
    private static final float THREAD = 1.5f;
    private static final int SHADE = 0x50060A18;
    private static final int RAIL = 0xB0141A3A;
    /** Its light in the middle: its ends, that move, are the brightest. */
    private static final float DIM = 0.55f;

    private PostureBar() {
    }

    /** The same as a thread of light, brighter towards its ends. */
    static void thread(GuiGraphics graphics, float middle, float y, int half, float share, boolean broken, float alpha) {
        int color = broken ? BROKEN : FastColor.ARGB32.lerp(share, LOW, FULL);
        SlantPainter whole = new SlantPainter(graphics, middle - half, y, 2 * half, THREAD, 0, false);
        whole.frame(UiSkin.fade(SHADE, alpha), 1);
        whole.slab(0, 1, 0, 1, UiSkin.fade(RAIL, alpha), UiSkin.fade(RAIL, alpha));
        for (boolean left : new boolean[] {true, false}) {
            SlantPainter painter = new SlantPainter(graphics, left ? middle - half : middle, y, half, THREAD, 0, left);
            painter.slab(0, broken ? 1 : share, 0, 1, UiSkin.fade(color, DIM * alpha), UiSkin.fade(color, DIM * alpha));
            painter.shine(0, broken ? 1 : share, UiSkin.fade(color, alpha));
        }
        graphics.flush();
    }

    /** @param half half of its width when whole, in pixels, and {@code share} what is left of it, 0 to 1 */
    static void draw(GuiGraphics graphics, int middle, int y, int half, int height, float share, boolean broken, float alpha) {
        graphics.fill(middle - half - 1, y - 1, middle + half + 1, y + height + 1, UiSkin.fade(BACK, alpha));
        int left = broken ? half : Math.round(half * share);
        graphics.fill(middle - left, y, middle + left, y + height, UiSkin.fade(broken ? BROKEN : FastColor.ARGB32.lerp(share, LOW, FULL), alpha));
    }
}
