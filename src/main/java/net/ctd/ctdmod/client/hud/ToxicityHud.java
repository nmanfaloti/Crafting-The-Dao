package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.client.combat.hud.CombatHud;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.toxicity.ToxicitySettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Toxicity, a thin line just over the Qi bar, shown while the player has some. Its colour warns of the
 * thresholds, and the text at its end tells the effect: pills weakened, meditation slowed, Qi deviated.
 */
public final class ToxicityHud {
    private static final int WIDTH = 182;
    private static final int HEIGHT = 2;
    /** Height above the bottom of the screen (the Qi bar is at 50). */
    private static final int BOTTOM_OFFSET = 61;
    private static final int LOW = 0xFF6FB34A;
    private static final int WEAK = 0xFFC9B23A;
    private static final int SLOW = 0xFFD9682E;
    private static final int DEVIATED = 0xFFE04FA8;

    private ToxicityHud() {
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        float toxicity = CTDClientState.toxicity();
        if (toxicity <= 0f) {
            return;
        }
        int x = screenWidth / 2 - WIDTH / 2;
        int y = screenHeight - BOTTOM_OFFSET - CombatHud.raise();
        UiSkin.trait(graphics, UiSkin.Motif.STAR, x, y, WIDTH, HEIGHT, toxicity / ToxicitySettings.MAX, color(toxicity));
        UiSkin.legende(graphics, Component.translatable("hud.ctdmod.toxicity"), effect(toxicity), x, y, WIDTH, color(toxicity), 1f);
    }

    private static Component effect(float toxicity) {
        if (CTDClientState.isQiDeviated()) {
            return Component.translatable("hud.ctdmod.toxicity.deviated");
        }
        if (toxicity >= ToxicitySettings.SLOWER_MEDITATION) {
            return Component.translatable("hud.ctdmod.toxicity.slower");
        }
        return toxicity >= ToxicitySettings.WEAKER_PILLS ? Component.translatable("hud.ctdmod.toxicity.weaker")
                : Component.literal(Integer.toString((int) toxicity));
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
