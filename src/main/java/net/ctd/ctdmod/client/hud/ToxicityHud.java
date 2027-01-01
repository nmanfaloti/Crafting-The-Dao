package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.combat.hud.CombatHud;
import net.minecraft.client.gui.GuiGraphics;

/** The toxicity when the bars of the game are kept: over the end of the bar of Qi. Those of the mod show their own. */
public final class ToxicityHud {
    /** Right end and height of the place over the bar of Qi. */
    private static final int BESIDE = 91;
    private static final int BOTTOM = 61;

    private ToxicityHud() {
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        if (!CombatHud.isShown()) {
            ToxicityGauge.drawBefore(graphics, screenWidth / 2f + BESIDE, screenHeight - BOTTOM - CombatHud.raise(), true, 1);
        }
    }
}
