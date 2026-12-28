package net.ctd.ctdmod.client.insight;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightSources;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Draws the insight tooltip of the block the player looks at, next to the crosshair (like
 * Create's goggle overlay). Uses the mod's UI widgets and theme.
 */
public final class InsightOverlay {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "insight");

    /** Distance from the crosshair to the tooltip, in GUI pixels. */
    private static final int OFFSET_X = 16;
    private static final int OFFSET_Y = -8;
    private static final int PADDING = 4;
    private static final int LINE_GAP = 2;
    /** Text width before wrapping, in GUI pixels. */
    private static final int WRAP_WIDTH = 180;

    private static final float FADE_IN_MS = 250f;

    /** Block looked at and since when, for the fade in; {@code null} when nothing is shown. */
    private static BlockPos shownPos;
    private static long shownMillis;

    private InsightOverlay() {
    }

    @Nullable
    private static InsightProvider providerAt(InsightContext context) {
        return context.level().getBlockEntity(context.pos()) instanceof InsightProvider entity ? entity
                : context.level().getBlockState(context.pos()).getBlock() instanceof InsightProvider block ? block : null;
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, ID, InsightOverlay::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        BlockPos before = shownPos;
        shownPos = null;
        if (minecraft.options.hideGui || minecraft.screen != null || minecraft.player == null) {
            return;
        }
        InsightContext context = lookedAt(minecraft);
        InsightProvider provider = context == null ? null : providerAt(context);
        if (provider == null) {
            return;
        }

        InsightTooltip tooltip = new InsightTooltip();
        provider.addInsight(tooltip, context);
        List<InsightTooltip.Line> lines = tooltip.visibleLines(context.hasInsight(), context.sneaking());
        if (lines.isEmpty()) {
            return;
        }

        UiPanel panel = build(context, provider.insightTitle(context), lines);
        panel.measure(minecraft.font);
        panel.setPosition(graphics.guiWidth() / 2 + OFFSET_X, graphics.guiHeight() / 2 + OFFSET_Y);
        shownPos = context.pos();
        if (!shownPos.equals(before)) {
            shownMillis = Util.getMillis();
        }
        UiSkin.avecOpacite(graphics, (Util.getMillis() - shownMillis) / FADE_IN_MS, () ->
                panel.render(new UiContext(graphics, minecraft.font, -1, -1, delta.getGameTimeDeltaPartialTick(false))));
    }

    /** The block the player looks at, or {@code null}. */
    private static InsightContext lookedAt(Minecraft minecraft) {
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        LocalPlayer player = minecraft.player;
        Level level = player.level();
        BlockPos pos = hit.getBlockPos();
        return new InsightContext(player, level, pos, InsightSources.hasInsight(player), player.isShiftKeyDown());
    }

    private static UiPanel build(InsightContext context, Component title, List<InsightTooltip.Line> lines) {
        UiPanel panel = UiPanel.column(LINE_GAP);
        panel.padding(PADDING);
        if (context.hasInsight()) {
            panel.add(UiLabel.of(title).title().color(UiTheme.TEXT_TITLE));
        }
        for (InsightTooltip.Line line : lines) {
            Component text = Component.literal(line.kind().icon() + " ").append(line.text());
            panel.add(UiLabel.of(text).color(line.kind().color()).wrap(WRAP_WIDTH));
        }
        return panel;
    }
}
