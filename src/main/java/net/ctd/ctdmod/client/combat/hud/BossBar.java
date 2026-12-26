package net.ctd.ctdmod.client.combat.hud;

import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.hud.LifeBar;
import net.ctd.ctdmod.client.ui.SlantPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/** The bars of the bosses in the look of the mod, larger, at the top of the screen. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class BossBar {
    private static final int WIDTH = 230;
    private static final int MARGIN = 20;
    private static final int HEIGHT = 7;
    private static final int STEP = 28;
    /** The name, over the place the game gives to the bar. */
    private static final int NAME_UP = 8;
    private static final int VEIL_X = 30;
    private static final int VEIL_UP = 14;
    private static final int VEIL_HEIGHT = 34;

    private static final Map<LerpingBossEvent, UiBlade> BLADES = new WeakHashMap<>();

    private BossBar() {
    }

    @SubscribeEvent
    static void onBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (event.isCanceled() || !ClientConfig.COMBAT_HUD.get()) {
            return;
        }
        event.setCanceled(true);
        event.setIncrement(STEP);
        GuiGraphics graphics = event.getGuiGraphics();
        LerpingBossEvent boss = event.getBossEvent();
        int width = Math.min(WIDTH, graphics.guiWidth() - 2 * MARGIN);
        int x = (graphics.guiWidth() - width) / 2;
        int y = event.getY() + 4;
        UiSkin.voile(graphics, x - VEIL_X, y - VEIL_UP, width + 2 * VEIL_X, VEIL_HEIGHT, 1);
        BLADES.computeIfAbsent(boss, now -> new UiBlade()).draw(graphics, new UiBlade.Place(x, y, width, HEIGHT, false), boss.getProgress(), look(boss.getColor()), 1);
        for (int i = 1; i < parts(boss.getOverlay()); i++) {
            int mark = x + width * i / parts(boss.getOverlay());
            graphics.fill(mark, y, mark + 1, y + HEIGHT, UiTheme.PANEL_BACKGROUND);
        }
        var font = Minecraft.getInstance().font;
        Component name = UiSkin.titre(boss.getName());
        graphics.drawString(font, name.getVisualOrderText(), (graphics.guiWidth() - font.width(name)) / 2f, y - NAME_UP - 3, UiTheme.TEXT_TITLE, true);
    }

    private static int parts(BossEvent.BossBarOverlay overlay) {
        return switch (overlay) {
            case PROGRESS -> 1;
            case NOTCHED_6 -> 6;
            case NOTCHED_10 -> 10;
            case NOTCHED_12 -> 12;
            case NOTCHED_20 -> 20;
        };
    }

    private static SlantPainter.Look look(BossEvent.BossBarColor color) {
        return switch (color) {
            case PINK -> new SlantPainter.Look(0xFFD2458C, 0xFFFFA6D2);
            case BLUE -> new SlantPainter.Look(0xFF4A96E8, 0xFFC4E8FF);
            case RED -> LifeBar.LIFE;
            case GREEN -> new SlantPainter.Look(0xFF3FA055, 0xFFA6EBA8);
            case YELLOW -> new SlantPainter.Look(0xFFD79A22, 0xFFFFE08A);
            case PURPLE -> new SlantPainter.Look(0xFF8145C9, 0xFFD6ACFF);
            case WHITE -> new SlantPainter.Look(0xFFB9B6C4, 0xFFFFFFFF);
        };
    }
}
