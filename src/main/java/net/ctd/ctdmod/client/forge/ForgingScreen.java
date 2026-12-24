package net.ctd.ctdmod.client.forge;

import java.util.function.Function;

import net.ctd.ctdmod.client.minigame.MiniGameKeys;
import net.ctd.ctdmod.client.minigame.MiniGameScreen;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiProgressBar;
import net.ctd.ctdmod.forge.ForgingGame;
import net.ctd.ctdmod.forge.ForgingGame.Stage;
import net.ctd.ctdmod.forge.ForgingGame.State;
import net.ctd.ctdmod.forge.trial.Melting;
import net.ctd.ctdmod.forge.trial.Quenching;
import net.ctd.ctdmod.forge.trial.Shaping;
import net.ctd.ctdmod.forge.trial.Trial;
import net.ctd.ctdmod.forge.trial.Veins;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.network.chat.Component;

/** Screen of the forging: the board of the current trial above the hotbar, what the weapon will be on the right. The anvil stays visible. */
public class ForgingScreen extends MiniGameScreen<State> {
    private static final String KEY = "minigame.ctdmod.forging";
    private static final int WIDTH = ForgeBoards.WIDTH;
    private static final int SIDE = 112;

    public ForgingScreen(int sessionId, State initialState) {
        super(Component.translatable(KEY), sessionId, initialState);
    }

    @Override
    protected void build() {
        add(UiPanel.column(4,
                melting().visibleWhen(() -> state().view() instanceof Melting.View),
                shaping().visibleWhen(() -> state().view() instanceof Shaping.View),
                veins().visibleWhen(() -> state().view() instanceof Veins.View),
                quenching().visibleWhen(() -> state().view() instanceof Quenching.View),
                choice().visibleWhen(() -> state().stage() == Stage.CHOICE),
                UiLabel.of(Component.translatable(KEY + ".exploding")).color(UiTheme.DANGER_TEXT).visibleWhen(() -> state().stage() == Stage.EXPLODING),
                UiLabel.of(() -> Component.translatable(KEY + ".over", rank().displayName())).color(UiTheme.GOOD_TEXT).visibleWhen(() -> state().stage() == Stage.OVER)),
                ForgingScreen::aboveHotbar);
        add(UiPanel.column(4,
                UiLabel.of(() -> Component.translatable(KEY + ".rank", rank().displayName())).wrap(SIDE),
                UiLabel.of(() -> Component.translatable(KEY + ".folds", Component.translatable("forge.ctdmod.refinement." + state().folds()))).wrap(SIDE)
                        .visibleWhen(() -> state().folds() > 0),
                UiLabel.of(Component.translatable("forge.ctdmod.conflict.mastered")).wrap(SIDE).color(UiTheme.GOOD_TEXT).visibleWhen(() -> state().mastered()),
                UiLabel.of(() -> Component.translatable(KEY + ".instability", state().reds(), state().maxReds())).wrap(SIDE)
                        .color(UiTheme.DANGER_TEXT).visibleWhen(() -> state().maxReds() > 0),
                new UiProgressBar(SIDE, 5, () -> (float) state().reds() / Math.max(1, state().maxReds()))
                        .colors(UiTheme.WARNING, UiTheme.DANGER).visibleWhen(() -> state().maxReds() > 0),
                UiLabel.of(Component.translatable(KEY + ".leave")).wrap(SIDE).color(UiTheme.TEXT_HINT).visibleWhen(() -> state().stage() == Stage.MELTING)),
                (panel, screenWidth, screenHeight) -> panel.setPosition(screenWidth - panel.width() - 6, 6));
    }

    private static void aboveHotbar(UiElement panel, int screenWidth, int screenHeight) {
        panel.setPosition(Math.max(4, (screenWidth - panel.width()) / 2), Math.max(4, screenHeight - panel.height() - 26));
    }

    private WeaponRank rank() {
        return WeaponRank.values()[state().rank()];
    }

    /** A number of the trial being played, smoothed between two ticks; the previous state may be of another trial. */
    private <V extends Trial.View> float smooth(Class<V> kind, Function<V, Float> number) {
        float now = number.apply(kind.cast(state().view()));
        return lerp(kind.isInstance(previousState().view()) ? number.apply(kind.cast(previousState().view())) : now, now);
    }

    private static UiLabel title(String trial) {
        return UiLabel.of(Component.translatable(KEY + "." + trial)).color(UiTheme.TEXT_TITLE);
    }

    private static UiLabel hint(java.util.function.Supplier<Component> text) {
        return UiLabel.of(text).wrap(WIDTH).color(UiTheme.TEXT_HINT);
    }

    private UiElement melting() {
        return UiContainer.column(4, title("melting"),
                new ForgeBoards.Fire(() -> (Melting.View) state().view(), () -> smooth(Melting.View.class, Melting.View::temperature), this::choose),
                hint(() -> Component.translatable(KEY + ".melting." + ((Melting.View) state().view()).climate().name().toLowerCase(java.util.Locale.ROOT),
                        MiniGameKeys.primaryKeyName())),
                hint(() -> Component.translatable(KEY + ".melting.pour")));
    }

    private UiElement shaping() {
        return UiContainer.column(4, title("shaping"),
                new ForgeBoards.Piece(() -> (Shaping.View) state().view(), () -> needle()),
                UiContainer.row(12,
                        UiLabel.of(() -> Component.translatable(KEY + ".shaping.blows", ((Shaping.View) state().view()).blows(), ((Shaping.View) state().view()).maxBlows())),
                        UiLabel.of(() -> Component.translatable(KEY + ".shaping.reheat", MiniGameKeys.SECONDARY.getTranslatedKeyMessage(),
                                ((Shaping.View) state().view()).reheats())).color(UiTheme.WARNING)),
                hint(() -> Component.translatable(KEY + ".shaping.how", MiniGameKeys.primaryKeyName())));
    }

    /** Never smoothed over the jump of the hammer to its new place. */
    private float needle() {
        Shaping.View now = (Shaping.View) state().view();
        boolean moving = previousState().view() instanceof Shaping.View before && before.ready() && now.ready();
        return moving ? smooth(Shaping.View.class, Shaping.View::needle) : now.needle();
    }

    private UiElement veins() {
        return UiContainer.column(4, title("veins"),
                new ForgeBoards.Sphere(() -> (Veins.View) state().view(), () -> smooth(Veins.View.class, Veins.View::turn), state().weapon(), this::choose),
                UiLabel.of(() -> {
                    Veins.View view = (Veins.View) state().view();
                    return Component.translatable(KEY + ".veins." + (view.done() == 0 ? "start" : view.defeating() ? "defeats" : "feeds"), view.last().displayName());
                }).wrap(WIDTH),
                hint(() -> Component.translatable(KEY + ".veins." + (((Veins.View) state().view()).defeating() ? "defeats_all" : "feeds_all"))));
    }

    private UiElement quenching() {
        return UiContainer.column(4, title("quenching"),
                new ForgeBoards.Bath(() -> (Quenching.View) state().view(), () -> smooth(Quenching.View.class, Quenching.View::temperature)),
                UiLabel.of(() -> {
                    Quenching.View view = (Quenching.View) state().view();
                    return Component.translatable(KEY + ".quenching.step", Math.min(view.step() + 1, view.steps()), view.steps());
                }),
                hint(() -> Component.translatable(KEY + ".quenching.how", MiniGameKeys.primaryKeyName())));
    }

    private UiElement choice() {
        return UiContainer.column(5,
                UiLabel.of(Component.translatable(KEY + ".choice")).wrap(WIDTH),
                UiContainer.row(6,
                        new UiButton((WIDTH - 6) / 2, 18, Component.translatable(KEY + ".fold"), () -> choose(ForgingGame.FOLD)),
                        new UiButton((WIDTH - 6) / 2, 18, Component.translatable(KEY + ".keep"), () -> choose(ForgingGame.KEEP))));
    }

    private void choose(int number) {
        sendInput(MiniGameInput.choose(number));
    }
}
