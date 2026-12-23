package net.ctd.ctdmod.client.minigame;

import java.util.List;

import javax.annotation.Nullable;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/**
 * The keys of the mini-games, shared by all of them and rebindable in Options > Controls.
 * Each key drives one input channel ({@link MiniGameInput#channel()}): a game reads channel 0 for
 * its main action, 1 for a second one, and so on. Several keys may drive the same channel.
 * <p>
 * The keys only work inside a mini-game screen ({@link KeyConflictContext#GUI}), so they never
 * conflict with the in-game keys (Space can be both "jump" and "main action").
 */
public final class MiniGameKeys {
    private static final String CATEGORY = "key.categories.ctdmod";

    /** One key and the channel it drives. */
    public record Binding(KeyMapping key, int channel) {
    }

    public static final KeyMapping PRIMARY = key("primary", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_SPACE);
    public static final KeyMapping PRIMARY_ALT = key("primary_alt", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT);
    public static final KeyMapping SECONDARY = key("secondary", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_SHIFT);

    /** Add a line here to give the mini-games a new control. */
    public static final List<Binding> BINDINGS = List.of(
            new Binding(PRIMARY, MiniGameInput.PRIMARY),
            new Binding(PRIMARY_ALT, MiniGameInput.PRIMARY),
            new Binding(SECONDARY, MiniGameInput.SECONDARY));

    private MiniGameKeys() {
    }

    private static KeyMapping key(String name, InputConstants.Type type, int code) {
        return new KeyMapping("key.ctdmod.minigame." + name, KeyConflictContext.GUI, type, code, CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent event) {
        BINDINGS.forEach(binding -> event.register(binding.key()));
    }

    /** The binding of a keyboard key, or {@code null}. */
    @Nullable
    public static Binding forKey(int keyCode, int scanCode) {
        for (Binding binding : BINDINGS) {
            if (binding.key().matches(keyCode, scanCode)) {
                return binding;
            }
        }
        return null;
    }

    /** The binding of a mouse button, or {@code null}. */
    @Nullable
    public static Binding forMouse(int button) {
        for (Binding binding : BINDINGS) {
            if (binding.key().matchesMouse(button)) {
                return binding;
            }
        }
        return null;
    }

    /** Name of the key bound to the main action, for hints ("Hold [Space] to heat"). */
    public static Component primaryKeyName() {
        return PRIMARY.getTranslatedKeyMessage();
    }

    /** Name of the alternative key of the main action (right click by default). */
    public static Component primaryAltKeyName() {
        return PRIMARY_ALT.getTranslatedKeyMessage();
    }
}
