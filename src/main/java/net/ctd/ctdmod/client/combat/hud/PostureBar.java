package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FastColor;

/** A posture as a bar that closes on its middle as it wears out. */
final class PostureBar {
    private static final int BACK = 0x90100C08;
    private static final int FULL = 0xFFE8D9A8;
    private static final int LOW = 0xFFD9542E;
    private static final int BROKEN = 0xFFFF3020;

    private PostureBar() {
    }

    /** @param half half of its width when whole, in pixels, and {@code share} what is left of it, 0 to 1 */
    static void draw(GuiGraphics graphics, int middle, int y, int half, int height, float share, boolean broken, float alpha) {
        graphics.fill(middle - half - 1, y - 1, middle + half + 1, y + height + 1, UiSkin.fade(BACK, alpha));
        int left = broken ? half : Math.round(half * share);
        graphics.fill(middle - left, y, middle + left, y + height, UiSkin.fade(broken ? BROKEN : FastColor.ARGB32.lerp(share, LOW, FULL), alpha));
    }
}
