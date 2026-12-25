package net.ctd.ctdmod.client.forge;

import java.util.Optional;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.forge.weapon.ForgeScene;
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
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.forge.ForgeSkill;
import net.ctd.ctdmod.forge.trial.Heating;
import net.ctd.ctdmod.forge.trial.Pouring;
import net.ctd.ctdmod.forge.trial.Quenching;
import net.ctd.ctdmod.forge.trial.Shaping;
import net.ctd.ctdmod.forge.trial.Trial;
import net.ctd.ctdmod.forge.trial.Veins;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Screen of the forging: the board of the current trial above the hotbar, what the weapon will be on the right. The anvil stays visible. */
public class ForgingScreen extends MiniGameScreen<State> {
    /** From this height on, the whole board fits under the blade. */
    private static final int ROOMY = 380;
    private static final String KEY = "minigame.ctdmod.forging";
    private static final int WIDTH = ForgeBoards.WIDTH;
    private static final int SIDE = 112;
    private static final int SHEET_AFTER = 4300;

    private final BeatBoard beat = new BeatBoard(() -> (Heating.View) state().view(), this::sinceState, () -> minecraft.mouseHandler.isLeftPressed() || isHeld(MiniGameInput.PRIMARY), this::sendInput);
    private long bornAt;

    public ForgingScreen(int sessionId, State initialState) {
        super(Component.translatable(KEY), sessionId, initialState);
    }

    @Override
    protected void build() {
        add(UiPanel.column(4,
                melting().visibleWhen(() -> state().view() instanceof Heating.View),
                pouring().visibleWhen(() -> state().view() instanceof Pouring.View),
                shaping().visibleWhen(() -> state().view() instanceof Shaping.View),
                veins().visibleWhen(() -> state().view() instanceof Veins.View),
                quenching().visibleWhen(() -> state().view() instanceof Quenching.View),
                choice().visibleWhen(() -> state().stage() == Stage.CHOICE),
                UiLabel.of(Component.translatable(KEY + ".exploding")).color(UiTheme.DANGER_TEXT).visibleWhen(() -> state().stage() == Stage.EXPLODING)).visibleWhen(() -> state().stage() != Stage.OVER),
                ForgingScreen::aboveHotbar);
        add(UiPanel.column(4,
                UiLabel.of(() -> Component.translatable(KEY + ".rank", rank().displayName())).wrap(SIDE),
                UiLabel.of(() -> Component.translatable(KEY + ".flame", flame().orElse(Component.empty()))).wrap(SIDE).visibleWhen(() -> flame().isPresent()),
                UiLabel.of(() -> Component.translatable(KEY + ".folds", Component.translatable("forge.ctdmod.refinement." + state().folds()))).wrap(SIDE)
                        .visibleWhen(() -> state().folds() > 0),
                UiLabel.of(Component.translatable("forge.ctdmod.conflict.mastered")).wrap(SIDE).color(UiTheme.GOOD_TEXT).visibleWhen(() -> state().mastered()),
                UiLabel.of(() -> Component.translatable(KEY + ".instability", state().reds(), state().maxReds())).wrap(SIDE)
                        .color(UiTheme.DANGER_TEXT).visibleWhen(() -> state().maxReds() > 0),
                new UiProgressBar(SIDE, 5, () -> (float) state().reds() / Math.max(1, state().maxReds()))
                        .color(UiTheme.DANGER).visibleWhen(() -> state().maxReds() > 0),
                UiLabel.of(() -> skill()).wrap(SIDE).color(UiTheme.TEXT_HINT),
                new Pentagram(this::element).visibleWhen(() -> element().isPresent()),
                UiLabel.of(Component.translatable(KEY + ".leave")).wrap(SIDE).color(UiTheme.TEXT_HINT).visibleWhen(() -> state().stage() == Stage.MELTING || state().stage() == Stage.QUENCHING)).visibleWhen(() -> state().stage() != Stage.OVER),
                (panel, screenWidth, screenHeight) -> panel.setPosition(screenWidth - panel.width() - 6, 6));
    }

    /** Once the banner has passed, what the weapon is worth. */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (state().made().isEmpty()) {
            return;
        }
        long now = Util.getMillis();
        bornAt = bornAt == 0 ? now : bornAt;
        if (now - bornAt > SHEET_AFTER) {
            SoulsHud.sheet(graphics, font, state().made(), 10, Math.max(4, height / 2 - 80), now - bornAt - SHEET_AFTER);
            Component leave = Component.translatable(KEY + ".take");
            graphics.drawString(font, leave, (width - font.width(leave)) / 2, height - 34, UiTheme.TEXT_HINT);
        }
    }

    /** What is being played, for the scene in the world; null between two trials. */
    @Nullable
    public Trial.View trial() {
        return state().view();
    }

    /** Part of a tick gone since the last state came, 0 to 1. */
    public float sinceState() {
        return lerp(0, 1);
    }

    /** The circles are clicked on the piece itself. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int place = button == 0 && state().view() instanceof Shaping.View ? ForgeScene.placeAt(mouseX / width, mouseY / height, (double) width / height) : -1;
        if (place < 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        choose(place);
        return true;
    }

    private static void aboveHotbar(UiElement panel, int screenWidth, int screenHeight) {
        panel.setPosition(Math.max(4, (screenWidth - panel.width()) / 2), Math.max(4, screenHeight - panel.height() - 26));
    }

    private Optional<Component> flame() {
        return ForgeScene.flame(minecraft.gameRenderer.getMainCamera().getPosition());
    }

    private Optional<ForgeElement> element() {
        return ForgeScene.element(minecraft.gameRenderer.getMainCamera().getPosition());
    }

    private Component skill() {
        ForgeSkill skill = ForgeSkill.of(minecraft.player);
        return Component.translatable("forge_skill.ctdmod.line", skill.level(), Math.round(skill.mastery() * 100));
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
                beat,
                UiLabel.of(Component.translatable(KEY + ".melting.how", MiniGameKeys.primaryKeyName())).wrap(Heating.WIDTH).color(UiTheme.TEXT_HINT)
                        .visibleWhen(() -> height >= ROOMY || ((Heating.View) state().view()).verdict() == 0));
    }

    private UiElement pouring() {
        return UiContainer.column(4, title("pouring"),
                new ForgeBoards.Mould(() -> (Pouring.View) state().view(), () -> smooth(Pouring.View.class, Pouring.View::flow),
                        () -> smooth(Pouring.View.class, Pouring.View::fill)),
                hint(() -> Component.translatable(KEY + ".pouring.how", MiniGameKeys.primaryKeyName())),
                second("pouring"));
    }

    private UiElement shaping() {
        return UiContainer.column(4, title("shaping"),
                new ForgeBoards.Piece(() -> (Shaping.View) state().view(), this::sinceState, this::choose),
                UiContainer.row(12,
                        UiLabel.of(() -> Component.translatable(KEY + ".shaping.blows", ((Shaping.View) state().view()).blows(), ((Shaping.View) state().view()).maxBlows())),
                        UiLabel.of(() -> Component.translatable(KEY + ".shaping.faces", ((Shaping.View) state().view()).here(), ((Shaping.View) state().view()).there()))),
                UiLabel.of(() -> Component.translatable(KEY + ".shaping." + (bent() ? "bent" : "turn"), MiniGameKeys.SECONDARY.getTranslatedKeyMessage()))
                        .wrap(WIDTH).color(UiTheme.WARNING).visibleWhen(() -> bent() || ((Shaping.View) state().view()).here() == 0),
                new UiButton(WIDTH, 16, Component.translatable(KEY + ".shaping.reheat"), () -> choose(Shaping.REHEAT))
                        .visibleWhen(() -> ((Shaping.View) state().view()).reheats() > 0),
                hint(() -> Component.translatable(KEY + ".shaping.how", MiniGameKeys.primaryKeyName())).visibleWhen(this::explains),
                second("shaping").visibleWhen(this::explains));
    }

    /** On a small screen the board would hide the blade: its text goes away after the first gesture. */
    private boolean explains() {
        return height >= ROOMY || state().view() instanceof Shaping.View piece && piece.blows() == 0
                || state().view() instanceof Quenching.View bath && bath.step() == 0 && !bath.under() && bath.steam() == 0;
    }

    /** Whether the face that is up takes no more blows. */
    private boolean bent() {
        return state().view() instanceof Shaping.View piece && piece.bend() == (piece.back() ? -Shaping.MOST_BEND : Shaping.MOST_BEND);
    }

    /** What the second key does in a trial. */
    private static UiLabel second(String trial) {
        return hint(() -> Component.translatable(KEY + "." + trial + ".second", MiniGameKeys.SECONDARY.getTranslatedKeyMessage()));
    }

    private UiElement veins() {
        return UiContainer.column(4, title("veins"),
                new ForgeBoards.Sphere(() -> (Veins.View) state().view(), () -> smooth(Veins.View.class, Veins.View::turn), state().weapon(), this::choose),
                UiLabel.of(() -> {
                    Veins.View view = (Veins.View) state().view();
                    return Component.translatable(KEY + ".veins." + (view.done() == 0 ? "start" : view.defeating() ? "defeats" : "feeds"), view.last().displayName());
                }).wrap(WIDTH),
                hint(() -> Component.translatable(KEY + ".veins." + (((Veins.View) state().view()).defeating() ? "defeats_all" : "feeds_all"))),
                hint(() -> Component.translatable(KEY + ".veins.how")).visibleWhen(() -> ((Veins.View) state().view()).done() == 0),
                second("veins"));
    }

    private UiElement quenching() {
        return UiContainer.column(4, title("quenching"),
                new ForgeBoards.Bath(() -> (Quenching.View) state().view(), () -> smooth(Quenching.View.class, Quenching.View::edge),
                        () -> smooth(Quenching.View.class, Quenching.View::back)),
                UiLabel.of(() -> {
                    Quenching.View view = (Quenching.View) state().view();
                    return Component.translatable(KEY + ".quenching.step", Math.min(view.step() + 1, view.steps()), view.steps());
                }),
                hint(() -> Component.translatable(KEY + ".quenching.how", MiniGameKeys.primaryKeyName())).visibleWhen(this::explains),
                second("quenching").visibleWhen(this::explains));
    }

    private UiElement choice() {
        return UiContainer.column(5,
                UiLabel.of(Component.translatable(KEY + ".choice")).wrap(WIDTH),
                UiContainer.row(6,
                        new UiButton((WIDTH - 6) / 2, 18, Component.translatable(KEY + ".fold"), () -> choose(ForgingGame.FOLD)),
                        new UiButton((WIDTH - 6) / 2, 18, Component.translatable(KEY + ".keep"), () -> choose(ForgingGame.KEEP))));
    }

    /** In the rhythm of the flame, the main key touches what is under the mouse. */
    @Override
    protected void sendInput(MiniGameInput input) {
        if (input.isPress(MiniGameInput.PRIMARY) && state().view() instanceof Heating.View) {
            beat.pressUnderMouse();
        } else {
            super.sendInput(input);
        }
    }

    private void choose(int number) {
        sendInput(MiniGameInput.choose(number));
    }
}
