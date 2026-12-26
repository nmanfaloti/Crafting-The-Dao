package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Posture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/** The posture of the player, over the rest: it closes on its middle as it wears out. */
public final class PosturePart implements HudPart {
    private static final int HALF = 60;
    private static final int HEIGHT = 3;
    private static final int TOP = 71;
    /** Alone, over the bars of Qi and toxicity. */
    private static final int ALONE_HALF = 50;
    private static final int ALONE_TOP = 74;

    @Override
    public void draw(Frame frame) {
        Fighter fighter = Fighter.of(frame.player());
        PostureBar.draw(frame.graphics(), frame.middle(), frame.bottom() - TOP, HALF, HEIGHT, fighter.posture().value() / Posture.MAX, fighter.isBroken(), frame.alpha());
    }

    /** Without the interface of the fight: only once it is worn. */
    public static void drawAlone(GuiGraphics graphics, int screenWidth, int screenHeight, Player player) {
        Fighter fighter = Fighter.of(player);
        float share = fighter.posture().value() / Posture.MAX;
        if (share < 1 && !CombatHud.isShown()) {
            PostureBar.draw(graphics, screenWidth / 2, screenHeight - ALONE_TOP - CombatHud.raise(), ALONE_HALF, HEIGHT, share, fighter.isBroken(), 1);
        }
    }
}
