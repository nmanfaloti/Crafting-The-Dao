package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.List;
import java.util.function.Function;

import net.ctd.ctdmod.alchemy.HeatGauge;
import net.ctd.ctdmod.alchemy.HeatGauge.Zone;
import net.ctd.ctdmod.alchemy.OpeningGesture;
import net.ctd.ctdmod.alchemy.RefiningGame.OpeningView;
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
import net.ctd.ctdmod.client.ui.widget.UiProgressBar;
import net.ctd.ctdmod.client.ui.widget.UiTimingBar;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * Screens of the games played on a cauldron: a skill check, so nothing to read. One block under the cauldron holds the one
 * gauge of the moment and the key that acts on it; colours and throbbing tell what to do.
 */
abstract class HeatScreen<S extends HeatGauge.View> extends MiniGameScreen<S> {
    private static final int GAUGE_WIDTH = 150;
    private static final int GAUGE_HEIGHT = 14;
    private static final int GLYPH_SIDE = 12;
    private static final int FLAME_HEIGHT = 20;
    /** Room for the hotbar and the messages above it. */
    private static final int MESSAGES_HEIGHT = 76;
    /** Room for the crosshair and the name of the ingredient under it. */
    private static final int CROSSHAIR_HEIGHT = 24;

    private final Function<S, OpeningView> gesture;

    /** @param gesture the needle of {@link #needlePart}, in the state of the game */
    protected HeatScreen(Component title, int sessionId, S initialState, Function<S, OpeningView> gesture) {
        super(title, sessionId, initialState);
        this.gesture = gesture;
    }

    protected OpeningView gesture() {
        return gesture.apply(state());
    }

    /** Above the messages shown over the hotbar, but never over the crosshair. */
    protected static void overHotbar(UiElement panel, int screenWidth, int screenHeight) {
        panel.setPosition((screenWidth - panel.width()) / 2,
                Math.max(screenHeight / 2 + CROSSHAIR_HEIGHT, screenHeight - MESSAGES_HEIGHT - panel.height()));
    }

    /** The temperature to keep in the green zone, and the key that heats, red when it must be let go. */
    protected UiElement heatPart() {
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

    /**
     * Press while the needle crosses the bright zone, then see what it gave.
     *
     * @param result shown once pressed
     */
    protected UiElement needlePart(UiElement result) {
        return UiContainer.column(6,
                new UiTimingBar(GAUGE_WIDTH, GAUGE_HEIGHT, this::needleZones,
                        () -> lerp(gesture.apply(previousState()).needle(), gesture().needle())).needleSign(UiSkin.Motif.PILL).needleColor(() -> UiTheme.PROGRESS),
                new UiKeyCap(MiniGameKeys::primaryKeyName, this::isNeedleInZone, () -> isHeld(MiniGameInput.PRIMARY))
                        .visibleWhen(() -> gesture().pills() == 0),
                result.visibleWhen(() -> gesture().pills() > 0)).align(Align.CENTER);
    }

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

    private List<UiTimingBar.Zone> needleZones() {
        OpeningView view = gesture();
        return List.of(
                UiTimingBar.Zone.around(view.zoneCenter(), view.zoneWidth() * OpeningGesture.NEAR_FACTOR, UiTheme.BORDER_FAINT),
                UiTimingBar.Zone.around(view.zoneCenter(), view.zoneWidth(), UiTheme.PROGRESS));
    }

    private boolean isNeedleInZone() {
        OpeningView view = gesture();
        return view.ready() && view.pills() == 0 && Math.abs(view.needle() - view.zoneCenter()) <= view.zoneWidth() / 2;
    }
}
