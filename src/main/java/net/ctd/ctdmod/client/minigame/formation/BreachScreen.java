package net.ctd.ctdmod.client.minigame.formation;

import java.util.stream.IntStream;

import net.ctd.ctdmod.client.minigame.MiniGameKeys;
import net.ctd.ctdmod.client.minigame.MiniGameScreen;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiGlyph;
import net.ctd.ctdmod.client.ui.widget.UiKeyCap;
import net.ctd.ctdmod.formation.breach.BreachGame;
import net.ctd.ctdmod.formation.breach.BreachRules;
import net.ctd.ctdmod.formation.breach.SealView;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Screen of the mini-game to breach a formation: the seal, the mistakes left, the elements found and the two keys. */
public class BreachScreen extends MiniGameScreen<SealView> {
    private static final String KEY = "minigame.ctdmod.formation_breach";
    private static final int GAP = 6;
    private static final int GLYPH_GAP = 2;
    /** Between the seal and what is beside it. */
    private static final int SIDE_GAP = 12;
    /** With less room beside the seal, the counters have no title. */
    private static final int MIN_TITLE_WIDTH = 84;
    /** How far the keys are from the top of the page. */
    private static final int KEYS_TOP = 40;
    /** Room for the hotbar and the bars above it. */
    private static final int HOTBAR_HEIGHT = 62;
    private static final int LARGEST_SEAL = 280;
    private static final int GLYPH_SIDE = 12;

    private int heardMove;
    private int heardBeat;

    public BreachScreen(int sessionId, SealView initialState) {
        super(Component.translatable(KEY), sessionId, initialState);
        heardMove = initialState.moveTick();
    }

    // LAYOUT

    @Override
    protected void build() {
        UiElement keys = keys();
        keys.measure(font);
        int side = Math.min(LARGEST_SEAL, Math.min(height - HOTBAR_HEIGHT - GAP, width - 2 * (keys.width() + SIDE_GAP + GAP)));
        UiSeal seal = new UiSeal(side, this::state, this::previousState, this::lerp,
                BreachRules.of(minecraft.level).elements());
        int middle = (height - HOTBAR_HEIGHT + GAP) / 2;
        int beside = (width - side) / 2 - SIDE_GAP - Page.MARGIN;
        add(seal, (element, screenWidth, screenHeight) -> element.setPosition((screenWidth - side) / 2,
                middle - side / 2));
        add(beside < MIN_TITLE_WIDTH ? UiContainer.column(GAP, mistakes(), found()) : page(beside),
                (element, screenWidth, screenHeight) -> element.setPosition(Page.MARGIN, Page.MARGIN));
        add(keys, (element, screenWidth, screenHeight) -> element.setPosition(
                (screenWidth + side) / 2 + SIDE_GAP, Page.MARGIN + KEYS_TOP));
    }

    private UiElement page(int width) {
        return UiContainer.column(GAP * 2, Page.heading(Page.bigTitle(title).wrap(width), width),
                Page.section(Component.translatable(KEY + ".mistakes"), width, mistakes()),
                Page.section(Component.translatable(KEY + ".found"), width, found())
                        .visibleWhen(() -> state().isInMiddle()));
    }

    /** Those that can still be made. */
    private UiElement mistakes() {
        UiContainer lives = UiContainer.row(GLYPH_GAP);
        IntStream.range(0, state().maxMistakes()).forEach(i -> lives.add(new UiGlyph(UiSkin.Motif.STAR, GLYPH_SIDE,
                UiTheme.PROGRESS, () -> i < state().maxMistakes() - state().mistakes())));
        return lives;
    }

    /** The elements found in the middle. */
    private UiElement found() {
        UiContainer found = UiContainer.row(GLYPH_GAP);
        IntStream.range(0, state().memory().length()).forEach(i -> found.add(new UiGlyph(UiSkin.Motif.ESSENCES,
                GLYPH_SIDE, UiTheme.COLD_TEXT, () -> i < state().memory().found())));
        return found.visibleWhen(() -> state().isInMiddle());
    }

    private UiElement keys() {
        return UiContainer.column(GAP * 2,
                key(MiniGameInput.PRIMARY, MiniGameKeys.primaryKeyName()),
                key(MiniGameInput.SECONDARY, MiniGameKeys.SECONDARY.getTranslatedKeyMessage()));
    }

    private UiElement key(int channel, Component name) {
        return UiContainer.column(GLYPH_GAP, new UiKeyCap(() -> name, () -> false, () -> isHeld(channel)),
                Page.note(() -> Component.translatable(KEY + "." + useOf(channel))));
    }

    private String useOf(int channel) {
        return channel == MiniGameInput.SECONDARY ? "turn" : state().isInMiddle() ? "choose" : "jump";
    }

    /** The night, but the world stays sharp under it and the health clear: enemies may come. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Page.fadingNight(graphics, width, height - HOTBAR_HEIGHT);
    }

    // INPUT

    /** What the player sees now, so that the server judges their move on it. */
    @Override
    protected float pressValue() {
        return lerp(previousState().tick(), state().tick());
    }

    // SOUNDS

    @Override
    public void tick() {
        super.tick();
        SealView now = state();
        if (now.moveTick() != heardMove) {
            heardMove = now.moveTick();
            play(now);
        }
        int beat = now.tick() / BreachGame.BEAT_TICKS;
        if (beat != heardBeat) {
            heardBeat = beat;
            play(SoundEvents.WARDEN_HEARTBEAT, 1.5f, 0.8f);
        }
    }

    private void play(SealView now) {
        switch (now.lastMove()) {
            case CROSSED -> play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f + 0.15f * now.crossed(), 1);
            case WALL -> play(SoundEvents.SHIELD_BLOCK, 0.7f, 0.6f);
            case FALSE_OPENING -> play(SoundEvents.GLASS_BREAK, 0.7f, 0.8f);
            case RIGHT_ELEMENT -> play(SoundEvents.AMETHYST_BLOCK_CHIME, 1 + 0.15f * now.memory().found(), 1);
            case WRONG_ELEMENT -> play(SoundEvents.GLASS_BREAK, 0.5f, 0.8f);
            case NONE -> {
            }
        }
    }

    private void play(SoundEvent sound, float pitch, float volume) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }
}
