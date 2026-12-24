package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.alchemy.FusionOrder.Floating;
import net.ctd.ctdmod.alchemy.FusionOrder.Step;
import net.ctd.ctdmod.alchemy.OpeningGesture;
import net.ctd.ctdmod.alchemy.RefiningGame.OpeningView;
import net.ctd.ctdmod.alchemy.RefiningGame.Stage;
import net.ctd.ctdmod.alchemy.RefiningGame.State;
import net.ctd.ctdmod.alchemy.RefiningGame.Zone;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.client.alchemy.FusionCircle;
import net.ctd.ctdmod.client.flame.FlameSign;
import net.ctd.ctdmod.client.minigame.MiniGameKeys;
import net.ctd.ctdmod.client.minigame.MiniGameScreen;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContainer.Align;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiFade;
import net.ctd.ctdmod.client.ui.widget.UiGlyph;
import net.ctd.ctdmod.client.ui.widget.UiKeyCap;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiProgressBar;
import net.ctd.ctdmod.client.ui.widget.UiSteps;
import net.ctd.ctdmod.client.ui.widget.UiTimingBar;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Screen of the refining mini-game: a skill check, so nothing to read. One block under the cauldron holds the steps as
 * signs, the one gauge of the moment and the key that acts on it; colours and throbbing tell what to do.
 */
public class RefiningScreen extends MiniGameScreen<State> {
    private static final String KEY = "minigame.ctdmod.alchemy_refining";
    /** Plant, mingling essences, pill, open cauldron: one per {@link Stage}. */
    private static final List<UiSkin.Motif> STAGE_SIGNS = List.of(
            UiSkin.Motif.LEAF, UiSkin.Motif.ESSENCES, UiSkin.Motif.PILL, UiSkin.Motif.CAULDRON);
    private static final int GAUGE_WIDTH = 150;
    private static final int GAUGE_HEIGHT = 14;
    private static final int GLYPH_SIDE = 12;
    private static final int FLAME_HEIGHT = 20;
    /** Room for the hotbar and the messages above it. */
    private static final int MESSAGES_HEIGHT = 76;
    /** Room for the crosshair and the name of the ingredient under it. */
    private static final int CROSSHAIR_HEIGHT = 24;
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

    // LAYOUT

    @Override
    protected void build() {
        add(UiPanel.column(6,
                new UiSteps(STAGE_SIGNS, () -> state().stage().ordinal(), this::stageProgress),
                heatPart().visibleWhen(() -> state().stage().isHeated()),
                fusionPart().visibleWhen(() -> state().stage() == Stage.FUSION),
                openingPart().visibleWhen(() -> state().stage() == Stage.OPENING))
                .backdrop(UiSkin.Fond.ALCHIMIE).align(Align.CENTER), RefiningScreen::overHotbar);
        add(UiLabel.of(this::aimedName).color(this::aimedColor).shadow(), RefiningScreen::underCrosshair);
    }

    /** Above the messages shown over the hotbar, but never over the crosshair. */
    private static void overHotbar(UiElement panel, int screenWidth, int screenHeight) {
        panel.setPosition((screenWidth - panel.width()) / 2,
                Math.max(screenHeight / 2 + CROSSHAIR_HEIGHT, screenHeight - MESSAGES_HEIGHT - panel.height()));
    }

    private static void underCrosshair(UiElement label, int screenWidth, int screenHeight) {
        label.setPosition((screenWidth - label.width()) / 2, screenHeight / 2 + 12);
    }

    /** Extraction and Condensation: the temperature to keep in the green zone, and the key that heats, red when it must be let go. */
    private UiElement heatPart() {
        UiTimingBar gauge = new UiTimingBar(GAUGE_WIDTH, GAUGE_HEIGHT, this::heatZones,
                () -> lerp(previousState().temperature(), state().temperature())).needleSign(UiSkin.Motif.PILL).needleColor(this::needleColor);
        UiFade danger = new UiFade(new UiProgressBar(GAUGE_WIDTH, 4, () -> state().danger()).color(UiTheme.DANGER_TEXT).tip(FlameSign.tip()),
                () -> state().danger() > 0);
        UiKeyCap key = new UiKeyCap(MiniGameKeys::primaryKeyName, () -> state().zone() == Zone.COLD, () -> isHeld(MiniGameInput.PRIMARY))
                .heldColor(() -> state().zone() == Zone.HOT ? UiTheme.DANGER_TEXT : UiTheme.PROGRESS);
        return UiContainer.column(4,
                UiContainer.row(5,
                        new UiGlyph(UiSkin.Motif.FROST, GLYPH_SIDE, UiTheme.COLD_TEXT, () -> state().zone() == Zone.COLD),
                        gauge,
                        new FlameSign(GLYPH_SIDE, FLAME_HEIGHT, () -> state().zone() == Zone.HOT)).align(Align.CENTER),
                danger, key).align(Align.CENTER);
    }

    /** Fusion: the ingredients in order (or "?"), the next one lit. */
    private UiElement fusionPart() {
        UiContainer steps = UiContainer.row(4);
        for (int i = 0; i < AlchemyCauldronEntity.MAX_FLOATING; i++) {
            int index = i;
            steps.add(new UiFusionStep(() -> state().fusion().steps().get(index), () -> index == nextIndex())
                    .visibleWhen(() -> index < state().fusion().steps().size()));
        }
        return steps;
    }

    /** Opening: lift the lid while the needle crosses the bright zone, then see how many pills came out. */
    private UiElement openingPart() {
        return UiContainer.column(6,
                new UiTimingBar(GAUGE_WIDTH, GAUGE_HEIGHT, this::openingZones,
                        () -> lerp(previousState().opening().needle(), state().opening().needle())).needleSign(UiSkin.Motif.PILL).needleColor(() -> UiTheme.PROGRESS),
                new UiKeyCap(MiniGameKeys::primaryKeyName, this::isNeedleInZone, () -> isHeld(MiniGameInput.PRIMARY))
                        .visibleWhen(() -> state().opening().pills() == 0),
                new UiPills(() -> state().opening().pills(), () -> state().opening().maxPills())
                        .visibleWhen(() -> state().opening().pills() > 0)).align(Align.CENTER);
    }

    // WHERE THE REFINING IS

    /** Each heating is half of the refining. */
    private float stageProgress() {
        float progress = lerp(previousState().progress(), state().progress());
        return switch (state().stage()) {
            case EXTRACTION -> progress * 2;
            case CONDENSATION -> progress * 2 - 1;
            case FUSION -> {
                List<Step> steps = state().fusion().steps();
                yield steps.isEmpty() ? 0 : (float) steps.stream().filter(Step::added).count() / steps.size();
            }
            case OPENING -> 0;
        };
    }

    // GAUGES

    /** Cold on the left of the green zone, hot on its right. */
    private List<UiTimingBar.Zone> heatZones() {
        float center = lerp(previousState().zoneCenter(), state().zoneCenter());
        float half = lerp(previousState().zoneWidth(), state().zoneWidth()) / 2f;
        return List.of(
                new UiTimingBar.Zone(0f, center - half, 0xB06FA8F0),
                new UiTimingBar.Zone(center - half, center + half, UiTheme.GOOD_TEXT),
                new UiTimingBar.Zone(center + half, 1f, 0xB0F0603F));
    }

    /** Throbs red when an explosion is near. */
    private int needleColor() {
        if (state().danger() == 0) {
            return UiTheme.HIGHLIGHT;
        }
        float throb = 0.5f + 0.5f * Mth.sin(Util.getMillis() % 600 / 600f * Mth.TWO_PI);
        return FastColor.ARGB32.lerp(throb, UiTheme.DANGER_TEXT, UiTheme.HIGHLIGHT);
    }

    private List<UiTimingBar.Zone> openingZones() {
        OpeningView opening = state().opening();
        return List.of(
                UiTimingBar.Zone.around(opening.zoneCenter(), opening.zoneWidth() * OpeningGesture.NEAR_FACTOR, UiTheme.BORDER_FAINT),
                UiTimingBar.Zone.around(opening.zoneCenter(), opening.zoneWidth(), UiTheme.PROGRESS));
    }

    private boolean isNeedleInZone() {
        OpeningView opening = state().opening();
        return opening.ready() && opening.pills() == 0
                && Math.abs(opening.needle() - opening.zoneCenter()) <= opening.zoneWidth() / 2;
    }

    // FUSION

    /** The first ingredient not sent back yet, or -1. */
    private int nextIndex() {
        List<Step> steps = state().fusion().steps();
        for (int i = 0; i < steps.size(); i++) {
            if (!steps.get(i).added()) {
                return i;
            }
        }
        return -1;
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

    /** Green on the ingredient whose turn it is, for who knows the recipe. */
    private int aimedColor() {
        int next = nextIndex();
        boolean right = next >= 0 && aimedIngredient().filter(item ->
                ItemStack.isSameItemSameComponents(item.stack(), state().fusion().steps().get(next).stack())).isPresent();
        return right ? UiTheme.GOOD_TEXT : UiTheme.TEXT;
    }
}
