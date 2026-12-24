package net.ctd.ctdmod.client.flame;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameMastery;
import net.ctd.ctdmod.alchemy.flame.FlameSeedItem;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContainer.Align;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiProgressBar;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;

/**
 * What is written in the {@link InnerWorld} about the flame looked at: its name and the power it gives, and while the
 * player holds the crouch key, what it does.
 */
final class FlameCard {
    private static final int WRAP_WIDTH = 220;
    private static final int POWER_WIDTH = 90;
    private static final int GAP = 4;
    private static final int PADDING = 8;
    /** From the bottom of the screen, with room for the edge of the veil. */
    private static final int MARGIN = 12;
    private static final float UNFOLD_MS = 220f;

    /** How much of the details shows, 0 to 1. */
    private static float unfolded;
    private static long lastMillis;

    private FlameCard() {
    }

    static void render(GuiGraphics graphics, LocalPlayer player, Holder.Reference<AlchemyFlame> flame, boolean active, float opacity) {
        long now = Util.getMillis();
        float step = Math.min(100, now - lastMillis) / UNFOLD_MS;
        lastMillis = now;
        unfolded = Mth.clamp(unfolded + (Minecraft.getInstance().options.keyShift.isDown() ? step : -step), 0, 1);

        float power = FlameMastery.of(player, flame.value());
        UiContainer summary = UiContainer.column(GAP,
                UiLabel.of(AlchemyFlame.displayName(flame)).title().color(UiTheme.TEXT_TITLE),
                UiContainer.row(8,
                        UiLabel.of(Component.translatable("inner_world.ctdmod.power")).color(UiTheme.TEXT_HINT),
                        new UiProgressBar(POWER_WIDTH, 8, () -> power).color(0xFF000000 | flame.value().color())
                                .tip(FlameSign.tip(flame.value()))).align(Align.CENTER)).align(Align.CENTER);
        UiContainer details = UiContainer.column(GAP);
        // The colours of the tooltip are those of Minecraft: only the words are kept
        FlameSeedItem.describe(flame.value(), power).forEach(line ->
                details.add(UiLabel.of(line.copy().setStyle(Style.EMPTY)).wrap(WRAP_WIDTH).centered().color(UiTheme.TEXT)));
        if (active) {
            details.add(UiLabel.of(Component.translatable("inner_world.ctdmod.active")).color(UiTheme.TEXT_TITLE));
        }
        draw(graphics, summary, details.align(Align.CENTER), (float) Mth.smoothstep(unfolded), opacity);
    }

    /** When no flame is in sight. */
    static void renderHint(GuiGraphics graphics, float opacity) {
        draw(graphics, UiLabel.of(Component.translatable("inner_world.ctdmod.look")).color(UiTheme.TEXT_HINT), new UiSpacer(0, 0), 0, opacity);
    }

    /** The summary rises to make room for the details under it. */
    private static void draw(GuiGraphics graphics, UiElement summary, UiElement details, float unfolded, float opacity) {
        Font font = Minecraft.getInstance().font;
        summary.measure(font);
        details.measure(font);
        int width = Math.round(Mth.lerp(unfolded, summary.width(), Math.max(summary.width(), details.width())));
        int height = summary.height() + Math.round(unfolded * (details.height() + GAP));
        int middle = graphics.guiWidth() / 2;
        int top = graphics.guiHeight() - MARGIN - PADDING - height;
        summary.setPosition(middle - summary.width() / 2, top);
        details.setPosition(middle - details.width() / 2, top + summary.height() + GAP);
        UiContext context = new UiContext(graphics, font, -1, -1, 0);
        UiSkin.avecOpacite(graphics, opacity, () -> {
            // The inner world has its own stars
            UiSkin.voilePanneau(graphics, UiSkin.Fond.NUIT, middle - width / 2 - PADDING, top - PADDING, width + 2 * PADDING, height + 2 * PADDING);
            summary.render(context);
            UiSkin.avecOpacite(graphics, unfolded, () -> details.render(context));
        });
    }
}
