package net.ctd.ctdmod.client.minigame;

import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.ui.CTDScreen;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.minigame.MiniGameEndReason;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.network.MiniGameInputPayload;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Base screen of every mini-game, built with the mod's UI elements ({@link CTDScreen}). Subclasses
 * build their elements in {@link #build()}, reading the game from {@link #state()}.
 * <p>
 * This class:
 * <ul>
 * <li>receives the states sent by the server every tick, and keeps the previous one so that
 * drawings can be smoothed between ticks ({@link #lerp});</li>
 * <li>turns the {@link MiniGameKeys} (rebindable in Options > Controls) into {@code PRESS} /
 * {@code RELEASE} inputs on their channel; {@link #isHeld} tells which channels are held;</li>
 * <li>gives clicks to the UI elements (buttons...) first, then to the mouse-bound keys;</li>
 * <li>leaves the game when the player closes the screen (Escape), and closes itself when the
 * server ends the game;</li>
 * <li>steps aside while the game is played in the world ({@link #isPlayedInWorld}): the player moves and uses items,
 * and the same elements stay drawn over the game.</li>
 * </ul>
 *
 * @param <S> the state record of the game
 */
public abstract class MiniGameScreen<S> extends CTDScreen {
    private static final float FADE_IN_MS = 700f;

    private final int sessionId;
    private final Set<KeyMapping> pressed = new HashSet<>();
    private S previous;
    private S current;
    private long lastStateMillis;
    private boolean ended;
    /** Closed for a while, not for good: see {@link #isPlayedInWorld}. */
    private boolean steppedAside;
    /** First frame drawn, for the fade in; 0 before it. */
    private long shownMillis;

    protected MiniGameScreen(Component title, int sessionId, S initialState) {
        super(title);
        this.sessionId = sessionId;
        this.previous = initialState;
        this.current = initialState;
        this.lastStateMillis = Util.getMillis();
    }

    public int sessionId() {
        return sessionId;
    }

    // STATE

    /** Called by {@link ClientMiniGames} with every state the server sends. */
    void acceptState(S state) {
        previous = current;
        current = state;
        lastStateMillis = Util.getMillis();
    }

    /** Called by {@link ClientMiniGames} when the server ends the game (or the player left it). */
    void onEnded(MiniGameEndReason reason) {
        ended = true;
        if (minecraft != null && minecraft.screen == this) {
            minecraft.setScreen(null);
        }
    }

    /**
     * Whether, in the current state, the game is played in the world rather than on the screen (adding ingredients by
     * hand, hitting a block...). Meanwhile the elements are still drawn, but get neither mouse nor keys
     * (see {@link #onWorldClick} for clicks in the world).
     */
    protected boolean isPlayedInWorld() {
        return false;
    }

    /**
     * The player attacks or uses something while the game is played in the world.
     *
     * @return whether the click was for the game, and must do nothing else
     */
    protected boolean onWorldClick() {
        return false;
    }

    /** Opens or steps aside as the state asks. */
    void updatePresence(Minecraft minecraft) {
        if (isPlayedInWorld()) {
            if (minecraft.screen == this) {
                steppedAside = true;
                pressed.clear();
                minecraft.setScreen(null);
            }
        } else if (minecraft.screen != this) {
            steppedAside = false;
            minecraft.setScreen(this);
        }
    }

    /** Draws the elements over the game while it is played in the world. */
    void renderInWorld(Minecraft minecraft, GuiGraphics graphics, float partialTick) {
        if (width != graphics.guiWidth() || height != graphics.guiHeight()) {
            init(minecraft, graphics.guiWidth(), graphics.guiHeight());
        }
        render(graphics, -1, -1, partialTick);
    }

    protected S state() {
        return current;
    }

    protected S previousState() {
        return previous;
    }

    /** Value between the previous and the current state, for smooth drawings between ticks. */
    protected float lerp(float previousValue, float currentValue) {
        float t = Mth.clamp((Util.getMillis() - lastStateMillis) / 50f, 0f, 1f);
        return Mth.lerp(t, previousValue, currentValue);
    }

    // INPUT

    protected void sendInput(MiniGameInput input) {
        PacketDistributor.sendToServer(new MiniGameInputPayload(sessionId, input));
    }

    /** Whether a key of this channel is held down. */
    protected boolean isHeld(int channel) {
        for (MiniGameKeys.Binding binding : MiniGameKeys.BINDINGS) {
            if (binding.channel() == channel && pressed.contains(binding.key())) {
                return true;
            }
        }
        return false;
    }

    /** What to send with each press, see {@link MiniGameInput#value}. */
    protected float pressValue() {
        return 0;
    }

    /** Presses or releases a binding, and tells the server when its channel changes state. */
    private boolean handle(@Nullable MiniGameKeys.Binding binding, boolean down) {
        if (binding == null) {
            return false;
        }
        boolean wasHeld = isHeld(binding.channel());
        if (down) {
            pressed.add(binding.key());
        } else {
            pressed.remove(binding.key());
        }
        boolean held = isHeld(binding.channel());
        if (held != wasHeld) {
            sendInput(held ? MiniGameInput.press(binding.channel(), pressValue())
                    : MiniGameInput.release(binding.channel()));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return handle(MiniGameKeys.forKey(keyCode, scanCode), true) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return handle(MiniGameKeys.forKey(keyCode, scanCode), false) || super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return ui().mouseClicked(mouseX, mouseY, button)
                || handle(MiniGameKeys.forMouse(button), true)
                || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return handle(MiniGameKeys.forMouse(button), false) || super.mouseReleased(mouseX, mouseY, button);
    }

    // SCREEN

    /** The whole game appears smoothly. */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (shownMillis == 0) {
            shownMillis = Util.getMillis();
        }
        UiSkin.avecOpacite(graphics, (Util.getMillis() - shownMillis) / FADE_IN_MS,
                () -> super.render(graphics, mouseX, mouseY, partialTick));
    }

    /** Mini-games are played in the world: keep it sharp behind the screen. */
    @Override
    protected boolean blurBackground() {
        return false;
    }

    /** The world keeps running behind the game. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Leaving the screen any way other than the end of the game leaves the game. */
    @Override
    public void removed() {
        super.removed();
        // A button still held from the game must not break or use the block behind
        MiniGameInputGuard.activate();
        if (steppedAside) {
            return;
        }
        ClientMiniGames.markClosed(sessionId);
        if (!ended) {
            sendInput(MiniGameInput.abort());
        }
    }
}
