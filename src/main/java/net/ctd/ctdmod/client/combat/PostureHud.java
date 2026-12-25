package net.ctd.ctdmod.client.combat;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Posture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.player.Player;

/** The posture of the player, over the hotbar: it closes on its middle as it wears out. Only shown once it is worn. */
public final class PostureHud {
    private static final int WIDTH = 100;
    private static final int HEIGHT = 3;
    /** Above the bottom of the screen, over the bars of Qi and toxicity. */
    private static final int BOTTOM_OFFSET = 74;
    private static final int BACK = 0x90100C08;
    private static final int FULL = 0xFFE8D9A8;
    private static final int LOW = 0xFFD9542E;
    private static final int BROKEN = 0xFFFF3020;

    private PostureHud() {
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight, Player player) {
        Fighter fighter = Fighter.of(player);
        float share = fighter.posture().value() / Posture.MAX;
        if (share >= 1) {
            return;
        }
        int middle = screenWidth / 2;
        int y = screenHeight - BOTTOM_OFFSET;
        graphics.fill(middle - WIDTH / 2 - 1, y - 1, middle + WIDTH / 2 + 1, y + HEIGHT + 1, BACK);
        int half = fighter.isBroken() ? WIDTH / 2 : Math.round(WIDTH / 2f * share);
        graphics.fill(middle - half, y, middle + half, y + HEIGHT, fighter.isBroken() ? BROKEN : FastColor.ARGB32.lerp(share, LOW, FULL));
    }
}
