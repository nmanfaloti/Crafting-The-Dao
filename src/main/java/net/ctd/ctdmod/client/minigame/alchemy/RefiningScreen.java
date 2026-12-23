package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.alchemy.FusionOrder.Floating;
import net.ctd.ctdmod.alchemy.OpeningGesture;
import net.ctd.ctdmod.alchemy.RefiningGame.OpeningView;
import net.ctd.ctdmod.alchemy.RefiningGame.Stage;
import net.ctd.ctdmod.alchemy.RefiningGame.State;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.client.alchemy.FusionCircle;
import net.ctd.ctdmod.client.minigame.MiniGameKeys;
import net.ctd.ctdmod.client.minigame.MiniGameScreen;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiGauge;
import net.ctd.ctdmod.client.ui.widget.UiGauge.Band;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiProgressBar;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.client.ui.widget.UiTimingBar;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;

/**
 * Screen of the refining mini-game. Each stage has its part: the temperature gauge with the moving green zone, the
 * progress and an explosion countdown; the ingredients of the Fusion; the timing bar of the Opening. Placed on the right of the
 * screen so that the cauldron stays visible.
 */
public class RefiningScreen extends MiniGameScreen<State> {
    private static final String KEY = "minigame.ctdmod.alchemy_refining";
    private static final int INFO_WIDTH = 150;
    private static final int MARGIN = 20;
    /** Room for the hotbar and the messages above it. */
    private static final int MESSAGES_HEIGHT = 76;

    public RefiningScreen(int sessionId, State initialState) {
        super(Component.translatable(KEY), sessionId, initialState);
    }

    /** The ingredients of the Fusion float over the cauldron itself. */
    @Override
    protected boolean isPlayedInWorld() {
        return state().stage() == Stage.FUSION;
    }

    /** Sends back the ingredient the player aims at. */
    @Override
    protected boolean onWorldClick() {
        Optional<Floating> aimed = aimedIngredient();
        aimed.ifPresent(item -> sendInput(MiniGameInput.choose(item.place())));
        return aimed.isPresent();
    }

    private Optional<Floating> aimedIngredient() {
        return state().stage() == Stage.FUSION ? FusionCircle.aimed(state().fusion().pos(), 1f) : Optional.empty();
    }

    /** "Apple", or "2 × Apple". */
    private Component aimedName() {
        return aimedIngredient().map(Floating::stack).map(stack -> stack.getCount() == 1 ? stack.getHoverName()
                : Component.translatable("insight.ctdmod.alchemy_cauldron.count", stack.getCount(), stack.getHoverName()))
                .orElse(Component.empty());
    }

    @Override
    protected void build() {
        add(UiPanel.column(8,
                UiLabel.of(title).color(UiTheme.TEXT_TITLE).centered(),
                UiLabel.of(() -> Component.translatable(KEY + ".stage",
                        Component.translatable(KEY + ".stage." + state().stage().key()))),
                heatPart().visibleWhen(() -> state().stage().isHeated()),
                fusionPart().visibleWhen(() -> state().stage() == Stage.FUSION),
                openingPart().visibleWhen(() -> state().stage() == Stage.OPENING),
                UiLabel.of(this::masteryText)),
                RefiningScreen::besideCauldron);
        add(UiLabel.of(this::aimedName).color(UiTheme.TEXT_TITLE), RefiningScreen::underCrosshair);
    }

    private static void underCrosshair(UiElement label, int screenWidth, int screenHeight) {
        label.setPosition((screenWidth - label.width()) / 2, screenHeight / 2 + 12);
    }

    /** On the right, half way up, but above the messages shown over the hotbar. */
    private static void besideCauldron(UiElement panel, int screenWidth, int screenHeight) {
        int middle = (screenHeight - panel.height()) / 2;
        int highest = screenHeight - MESSAGES_HEIGHT - panel.height();
        panel.setPosition(screenWidth - panel.width() - MARGIN, Math.max(4, Math.min(middle, highest)));
    }

    /** Extraction and Condensation: keep the temperature in the green zone. */
    private UiElement heatPart() {
        UiGauge gauge = new UiGauge(22, 150, this::bands, () -> lerp(previousState().temperature(), state().temperature()))
                .borderColor(this::gaugeBorder);
        gauge.tooltip(Component.translatable(KEY + ".gauge.tooltip"));

        UiContainer info = UiContainer.column(6,
                UiLabel.of(this::zoneText).color(this::zoneColor),
                new UiSpacer(1, 6),
                UiLabel.of(() -> isHeld(MiniGameInput.PRIMARY)
                                ? Component.translatable(KEY + ".hint.heating")
                                : Component.translatable(KEY + ".hint", MiniGameKeys.primaryKeyName(), MiniGameKeys.primaryAltKeyName()))
                        .wrap(INFO_WIDTH).color(UiTheme.TEXT_HINT),
                abortHint(),
                new UiSpacer(1, 6),
                UiLabel.of(Component.translatable(KEY + ".progress")),
                new UiProgressBar(INFO_WIDTH, 8, () -> lerp(previousState().progress(), state().progress())),
                UiLabel.of(Component.translatable(KEY + ".danger")).color(UiTheme.DANGER_TEXT)
                        .visibleWhen(() -> state().danger() > 0),
                new UiProgressBar(INFO_WIDTH, 5, () -> state().danger())
                        .colors(UiTheme.WARNING, UiTheme.DANGER)
                        .visibleWhen(() -> state().danger() > 0));
        return UiContainer.row(14, info, gauge);
    }

    /** Fusion: the ingredients in order (or "?"), and what was added so far. */
    private UiElement fusionPart() {
        UiContainer steps = UiContainer.row(4);
        for (int i = 0; i < AlchemyCauldronEntity.MAX_FLOATING; i++) {
            int index = i;
            steps.add(new UiFusionStep(() -> state().fusion().steps().get(index))
                    .visibleWhen(() -> index < state().fusion().steps().size()));
        }
        return UiContainer.column(6,
                steps,
                UiLabel.of(Component.translatable(KEY + ".fusion.hint")).wrap(INFO_WIDTH).color(UiTheme.TEXT),
                UiLabel.of(Component.translatable(KEY + ".fusion.unknown")).wrap(INFO_WIDTH).color(UiTheme.TEXT_HINT)
                        .visibleWhen(() -> state().fusion().steps().stream().anyMatch(step -> step.stack().isEmpty())),
                UiLabel.of(() -> Component.translatable(KEY + ".fusion.mistakes", state().fusion().mistakes()))
                        .color(UiTheme.DANGER_TEXT).visibleWhen(() -> state().fusion().mistakes() > 0),
                UiLabel.of(Component.translatable(KEY + ".fusion.leave")).wrap(INFO_WIDTH).color(UiTheme.TEXT_HINT));
    }

    /** Opening: lift the lid while the needle crosses the bright zone. */
    private UiElement openingPart() {
        return UiContainer.column(6,
                new UiTimingBar(INFO_WIDTH + 30, 20, this::openingZones,
                        () -> lerp(previousState().opening().needle(), state().opening().needle())),
                UiLabel.of(this::openingText).wrap(INFO_WIDTH + 30).color(this::openingColor));
    }

    private static UiElement abortHint() {
        return UiLabel.of(Component.translatable("minigame.ctdmod.hint.abort")).wrap(INFO_WIDTH).color(UiTheme.TEXT_HINT);
    }

    private Component masteryText() {
        return Component.translatable(KEY + ".mastery", Math.round(state().mastery() * 100));
    }

    // OPENING

    private List<UiTimingBar.Zone> openingZones() {
        OpeningView opening = state().opening();
        return List.of(
                UiTimingBar.Zone.around(opening.zoneCenter(), opening.zoneWidth() * OpeningGesture.NEAR_FACTOR, UiTheme.BORDER_DARK),
                UiTimingBar.Zone.around(opening.zoneCenter(), opening.zoneWidth(), UiTheme.PROGRESS_TOP));
    }

    private Component openingText() {
        OpeningView opening = state().opening();
        if (opening.pills() > 0) {
            return Component.translatable(KEY + ".opening.result", opening.pills(), opening.maxPills());
        }
        return opening.ready()
                ? Component.translatable(KEY + ".opening.hint", MiniGameKeys.primaryKeyName(), opening.maxPills())
                : Component.translatable(KEY + ".opening.wait");
    }

    private int openingColor() {
        OpeningView opening = state().opening();
        if (opening.pills() == 0) {
            return UiTheme.TEXT;
        }
        return opening.pills() == opening.maxPills() ? UiTheme.GOOD_TEXT : UiTheme.WARNING;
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
