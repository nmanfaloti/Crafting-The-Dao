package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Posture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/** The posture of the player, in the place of the experience: it closes on its middle as it wears out. */
public final class PosturePart implements HudPart {
    /** With its edge, exactly over the bar of experience. */
    private static final int HALF = 90;
    private static final int HEIGHT = 3;
    private static final int TOP = 28;
    /** Alone, between the bar of Qi and the messages. */
    private static final int ALONE_HALF = 45;
    private static final int ALONE_TOP = 62;

    @Override
    public void draw(Frame frame) {
        if (frame.player().getJumpRidingScale() > 0) {
            // The jump of a mount gathers there
            return;
        }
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
