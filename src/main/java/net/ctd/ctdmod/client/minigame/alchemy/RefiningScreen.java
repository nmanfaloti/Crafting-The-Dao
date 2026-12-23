package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.List;

import net.ctd.ctdmod.alchemy.RefiningGame.State;
import net.ctd.ctdmod.client.minigame.MiniGameKeys;
import net.ctd.ctdmod.client.minigame.MiniGameScreen;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiGauge;
import net.ctd.ctdmod.client.ui.widget.UiGauge.Band;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiProgressBar;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;

/**
 * Screen of the refining mini-game: a temperature gauge with the moving green zone, the stage, the
 * zone, the mastery, the refining progress and an explosion countdown. Placed on the right of the
 * screen so that the cauldron stays visible.
 */
public class RefiningScreen extends MiniGameScreen<State> {
    private static final String KEY = "minigame.ctdmod.alchemy_refining";
    private static final int INFO_WIDTH = 150;

    public RefiningScreen(int sessionId, State initialState) {
        super(Component.translatable(KEY), sessionId, initialState);
    }

    @Override
    protected void build() {
        UiGauge gauge = new UiGauge(22, 150, this::bands, () -> lerp(previousState().temperature(), state().temperature()))
                .borderColor(this::gaugeBorder);
        gauge.tooltip(Component.translatable(KEY + ".gauge.tooltip"));

        UiContainer info = UiContainer.column(6,
                UiLabel.of(() -> Component.translatable(KEY + ".stage",
                        Component.translatable(KEY + ".stage." + state().stage().key()))),
                UiLabel.of(this::zoneText).color(this::zoneColor),
                UiLabel.of(() -> Component.translatable(KEY + ".mastery", Math.round(state().mastery() * 100))),
                new UiSpacer(1, 6),
                UiLabel.of(() -> isHeld(MiniGameInput.PRIMARY)
                                ? Component.translatable(KEY + ".hint.heating")
                                : Component.translatable(KEY + ".hint", MiniGameKeys.primaryKeyName(), MiniGameKeys.primaryAltKeyName()))
                        .wrap(INFO_WIDTH).color(UiTheme.TEXT_HINT),
                UiLabel.of(Component.translatable("minigame.ctdmod.hint.abort"))
                        .wrap(INFO_WIDTH).color(UiTheme.TEXT_HINT),
                new UiSpacer(1, 6),
                UiLabel.of(Component.translatable(KEY + ".progress")),
                new UiProgressBar(INFO_WIDTH, 8, () -> lerp(previousState().progress(), state().progress())),
                UiLabel.of(Component.translatable(KEY + ".danger")).color(UiTheme.DANGER_TEXT)
                        .visibleWhen(() -> state().danger() > 0),
                new UiProgressBar(INFO_WIDTH, 5, () -> state().danger())
                        .colors(UiTheme.WARNING, UiTheme.DANGER)
                        .visibleWhen(() -> state().danger() > 0));

        add(UiPanel.column(8,
                UiLabel.of(title).color(UiTheme.TEXT_TITLE).centered(),
                UiContainer.row(14, info, gauge)),
                UiAnchor.RIGHT, 20);
    }

    // GAUGE

    /** Hot above the green zone, cold below it. */
    private List<Band> bands() {
        float center = lerp(previousState().zoneCenter(), state().zoneCenter());
        float half = lerp(previousState().zoneWidth(), state().zoneWidth()) / 2f;
        return List.of(
                new Band(center + half, 1f, 0xFFE0482F, UiTheme.darken(UiTheme.DANGER)),
                Band.solid(center - half, center + half, UiTheme.GOOD),
                new Band(0f, center - half, UiTheme.darken(UiTheme.COLD), UiTheme.COLD));
    }

    private int gaugeBorder() {
        if (state().danger() == 0) {
            return UiTheme.BORDER;
        }
        return (Util.getMillis() / 150) % 2 == 0 ? UiTheme.DANGER : UiTheme.WARNING;
    }

    // ZONE

    private Component zoneText() {
        return Component.translatable(KEY + ".zone." + switch (state().zone()) {
            case COLD -> "cold";
            case STABLE -> "stable";
            case HOT -> "hot";
        });
    }

    private int zoneColor() {
        return switch (state().zone()) {
            case COLD -> UiTheme.COLD_TEXT;
            case STABLE -> UiTheme.GOOD_TEXT;
            case HOT -> UiTheme.DANGER_TEXT;
        };
    }
}
