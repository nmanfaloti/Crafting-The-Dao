package net.ctd.ctdmod.client.flame;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameMastery;
import net.ctd.ctdmod.alchemy.flame.FlameSeedItem;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContainer.Align;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiRoots.Placement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiGlyph;
import net.ctd.ctdmod.client.ui.widget.UiKeyCap;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiProgressBar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/** What is written in the {@link InnerWorld} about the flame looked at: its name, its effects, the power it gives and how to choose it. */
final class FlameCard {
    private static final int WRAP_WIDTH = 220;
    private static final int POWER_WIDTH = 90;
    private static final int GLYPH_SIDE = 12;
    /** From the bottom of the screen, with room for the edge of the veil. */
    private static final int MARGIN = 12;

    private FlameCard() {
    }

    static void render(GuiGraphics graphics, LocalPlayer player, Holder.Reference<AlchemyFlame> flame, boolean active, float opacity) {
        float power = FlameMastery.of(player, flame.value());
        int color = 0xFF000000 | flame.value().color();
        UiContainer card = panel(4, UiLabel.of(AlchemyFlame.displayName(flame)).title().color(UiTheme.TEXT_TITLE));
        // The colours of the tooltip are those of Minecraft: only the words are kept
        FlameSeedItem.describe(flame.value(), power).forEach(line ->
                card.add(UiLabel.of(line.copy().setStyle(Style.EMPTY)).wrap(WRAP_WIDTH).centered().color(UiTheme.TEXT)));
        card.add(UiContainer.row(8,
                UiLabel.of(Component.translatable("inner_world.ctdmod.power")).color(UiTheme.TEXT_HINT),
                new UiProgressBar(POWER_WIDTH, 8, () -> power).color(color).tip(UiSkin.Motif.FLAME)).align(Align.CENTER));
        card.add(active
                ? UiContainer.row(5, new UiGlyph(UiSkin.Motif.FLAME, GLYPH_SIDE, color, () -> true),
                        UiLabel.of(Component.translatable("inner_world.ctdmod.active")).color(UiTheme.TEXT_TITLE)).align(Align.CENTER)
                : UiContainer.row(6, new UiKeyCap(() -> Minecraft.getInstance().options.keyAttack.getTranslatedKeyMessage(), () -> true, () -> false),
                        UiLabel.of(Component.translatable("inner_world.ctdmod.choose")).color(UiTheme.TEXT)).align(Align.CENTER));
        draw(graphics, card.align(Align.CENTER), opacity);
    }

    /** When no flame is in sight. */
    static void renderHint(GuiGraphics graphics, float opacity) {
        draw(graphics, panel(0, UiLabel.of(Component.translatable("inner_world.ctdmod.look")).color(UiTheme.TEXT_HINT)), opacity);
    }

    /** The inner world has its own stars. */
    private static UiContainer panel(int gap, UiElement first) {
        return UiPanel.column(gap, first).backdrop(UiSkin.Fond.NUIT);
    }

    private static void draw(GuiGraphics graphics, UiElement element, float opacity) {
        Minecraft minecraft = Minecraft.getInstance();
        element.measure(minecraft.font);
        Placement.anchored(UiAnchor.BOTTOM, MARGIN).place(element, graphics.guiWidth(), graphics.guiHeight());
        UiSkin.avecOpacite(graphics, opacity, () -> element.render(new UiContext(graphics, minecraft.font, -1, -1, 0)));
    }
}
