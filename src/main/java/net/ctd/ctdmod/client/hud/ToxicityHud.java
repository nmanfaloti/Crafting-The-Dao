package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.combat.hud.CombatHud;
import net.minecraft.client.gui.GuiGraphics;

/** Where the toxicity is shown out of a fight: over the hunger, else over the end of the bar of Qi. The interface of a fight shows its own. */
public final class ToxicityHud {
    /** Right end and height of the place over the bar of Qi. */
    private static final int BESIDE = 91;
    private static final int BOTTOM = 61;

    private static boolean overHunger;

    private ToxicityHud() {
    }

    /** With the hunger, before {@link #render}. */
    static void drawOverHunger(GuiGraphics graphics, float left, float right, float middle) {
        ToxicityGauge.drawBetween(graphics, left, right, middle);
        overHunger = true;
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        if (!overHunger && !CombatHud.isShown()) {
            ToxicityGauge.drawBefore(graphics, screenWidth / 2f + BESIDE, screenHeight - BOTTOM - CombatHud.raise(), 1);
        }
        overHunger = false;
    }
}
