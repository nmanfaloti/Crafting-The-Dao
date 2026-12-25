package net.ctd.ctdmod.client.combat;

import net.ctd.ctdmod.combat.Clash;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.ClashAction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** A clash as its player sees it: a ring closes on another, to click when they meet; under them, who is winning. */
public final class ClashHud {
    private static final int RADIUS = 15;
    private static final int FAR = 30;
    private static final int DOTS = 64;
    /** Under the middle of the screen, in pixels. */
    private static final int DOWN = 46;
    private static final int BAR = 45;
    private static final int BAR_HEIGHT = 4;
    /** Ticks what a click was worth is shown for. */
    private static final int SHOWN = 6;

    private static final int BACK = 0x90100C08;
    private static final int STILL = 0xFFE8D9A8;
    private static final int MOVING = 0xFFFFFFFF;
    private static final int GOOD = 0xFF7CE07A;
    private static final int BAD = 0xFFFF4A30;

    private ClashHud() {
    }

    public static void render(GuiGraphics graphics, int width, int height, Player player, float partialTick) {
        if (!(Fighter.of(player).action() instanceof ClashAction clash)) {
            return;
        }
        int x = width / 2;
        int y = height / 2 + DOWN;
        float time = clash.age() + partialTick;
        float left = 1 - Mth.frac(time / Clash.BEAT);
        int color = clash.sincePush() >= SHOWN ? STILL : clash.lastWasWell() ? GOOD : BAD;
        ring(graphics, x, y, RADIUS, 2, color);
        ring(graphics, x, y, RADIUS + FAR * left, 1, FastColor.ARGB32.color((int) (255 * (1 - 0.6f * left)), MOVING));
        int top = y + RADIUS + 10;
        int edge = x + BAR * clash.lead() / Clash.WINS;
        graphics.fill(x - BAR - 1, top - 1, x + BAR + 1, top + BAR_HEIGHT + 1, BACK);
        graphics.fill(Math.min(x, edge), top, Math.max(x, edge), top + BAR_HEIGHT, clash.lead() >= 0 ? GOOD : BAD);
        graphics.fill(x, top - 2, x + 1, top + BAR_HEIGHT + 2, MOVING);
        graphics.drawCenteredString(Minecraft.getInstance().font, Component.translatable("combat.ctdmod.clash"), x, top + BAR_HEIGHT + 5, STILL);
    }

    private static void ring(GuiGraphics graphics, int x, int y, float radius, int thick, int color) {
        for (int i = 0; i < DOTS; i++) {
            float angle = Mth.TWO_PI * i / DOTS;
            int px = Math.round(x + Mth.cos(angle) * radius);
            int py = Math.round(y + Mth.sin(angle) * radius);
            graphics.fill(px, py, px + thick, py + thick, color);
        }
    }
}
