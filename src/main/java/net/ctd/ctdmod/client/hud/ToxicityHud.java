package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.toxicity.ToxicitySettings;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Toxicity bar, just over the Qi bar, shown while the player has some. Its colour warns of the
 * thresholds: pills weakened, meditation slowed, Qi deviated.
 */
public final class ToxicityHud {
    private static final int WIDTH = 182;
    private static final int HEIGHT = 2;
    /** Height above the bottom of the screen (the Qi bar is at 50). */
    private static final int BOTTOM_OFFSET = 53;
    private static final int BACKGROUND = 0xAA101410;
    private static final int LOW = 0xFF6FB34A;
    private static final int WEAK = 0xFFC9B23A;
    private static final int SLOW = 0xFFD9682E;
    private static final int DEVIATED = 0xFFB0247A;

    private ToxicityHud() {
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        float toxicity = CTDClientState.toxicity();
        if (toxicity <= 0f) {
            return;
        }
        int x = screenWidth / 2 - WIDTH / 2;
        int y = screenHeight - BOTTOM_OFFSET;
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, BACKGROUND);
        int filled = Math.round(WIDTH * Math.min(1f, toxicity / ToxicitySettings.MAX));
        graphics.fill(x, y, x + filled, y + HEIGHT, color(toxicity));
    }

    private static int color(float toxicity) {
        if (CTDClientState.isQiDeviated()) {
            return DEVIATED;
        }
        if (toxicity >= ToxicitySettings.SLOWER_MEDITATION) {
            return SLOW;
        }
        return toxicity >= ToxicitySettings.WEAKER_PILLS ? WEAK : LOW;
    }
}
