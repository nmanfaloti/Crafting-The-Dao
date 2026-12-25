package net.ctd.ctdmod.client.combat;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Posture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/** The posture of the player, over the hotbar: it closes on its middle as it wears out. Only shown once it is worn. */
public final class PostureHud {
    private static final int WIDTH = 100;
    private static final int HEIGHT = 3;
    /** Above the bottom of the screen, over the bars of Qi and toxicity. */
    private static final int BOTTOM_OFFSET = 74;

    private PostureHud() {
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight, Player player) {
        Fighter fighter = Fighter.of(player);
        float share = fighter.posture().value() / Posture.MAX;
        if (share >= 1) {
            return;
        }
        PostureBar.draw(graphics, screenWidth / 2, screenHeight - BOTTOM_OFFSET, WIDTH / 2, HEIGHT, share, fighter.isBroken());
    }
}
