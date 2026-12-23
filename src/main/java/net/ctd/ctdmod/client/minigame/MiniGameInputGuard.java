package net.ctd.ctdmod.client.minigame;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

/**
 * Keeps the mouse from acting on the world right after a mini-game screen closes.
 * <p>
 * When a screen closes, Minecraft reads which buttons are physically held and presses them in the
 * world: a button still held from the game would break the block (attack) or use it again. After
 * {@link #activate()}, attacking and using are cancelled until the attack and use keys have been
 * released, and for at least {@link #MIN_DURATION_MS}.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class MiniGameInputGuard {
    /** Shortest time the guard lasts, even if the buttons were already released. */
    private static final long MIN_DURATION_MS = 250;

    private static boolean active;
    private static long activeUntil;

    private MiniGameInputGuard() {
    }

    /** Called when a mini-game screen closes, whatever the reason. */
    static void activate() {
        active = true;
        activeUntil = Util.getMillis() + MIN_DURATION_MS;
    }

    public static boolean isActive() {
        return active;
    }

    /** Cancels attacking, using and picking while the guard is on. */
    @SubscribeEvent
    static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (active) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** Lifts the guard once the buttons are released and the minimum time has passed. */
    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (!active) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean held = minecraft.options.keyAttack.isDown() || minecraft.options.keyUse.isDown();
        if (!held && Util.getMillis() >= activeUntil) {
            active = false;
        }
    }
}
