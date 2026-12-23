package net.ctd.ctdmod.client.fx;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Runs the {@link WorldEffect}s: ticks and draws them, and adds up what they do to the view of the player (shaking,
 * flashes, dark horizon), which follows the accessibility settings of the game.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class WorldEffects {
    private static final float SHAKE_ANGLE = 1.6f;
    private static final float DARK_RED = 0.07f;
    private static final float DARK_GREEN = 0.06f;
    private static final float DARK_BLUE = 0.12f;

    private static final List<WorldEffect> RUNNING = new ArrayList<>();

    private WorldEffects() {
    }

    public static void add(WorldEffect effect) {
        RUNNING.add(effect);
    }

    /** Plays a sound for the local player, fading with the distance up to {@code 16 × volume} blocks. */
    public static void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            minecraft.level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch, false);
        }
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (RUNNING.isEmpty() || minecraft.isPaused() || minecraft.level == null) {
            return;
        }
        new ArrayList<>(RUNNING).forEach(WorldEffect::tick);
        RUNNING.removeIf(WorldEffect::isOver);
    }

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || RUNNING.isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        FxBrush brush = new FxBrush(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(), camera);
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (WorldEffect effect : RUNNING) {
            if (nearness(effect, camera) > 0) {
                effect.render(brush, partialTick);
            }
        }
        brush.flush();
    }

    @SubscribeEvent
    static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        float shake = strongest(event.getCamera().getPosition(), effect -> effect.shake((float) event.getPartialTick()))
                * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (shake > 0.01f) {
            double time = System.nanoTime() / 1.0e9;
            event.setYaw(event.getYaw() + shake * SHAKE_ANGLE * (float) Math.sin(time * 71));
            event.setPitch(event.getPitch() + shake * SHAKE_ANGLE * (float) Math.sin(time * 83 + 1));
            event.setRoll(event.getRoll() + shake * (float) Math.sin(time * 59 + 2));
        }
    }

    @SubscribeEvent
    static void onFog(ViewportEvent.ComputeFogColor event) {
        float gloom = strongest(event.getCamera().getPosition(), effect -> effect.gloom((float) event.getPartialTick()));
        if (gloom > 0) {
            event.setRed(Mth.lerp(gloom, event.getRed(), DARK_RED));
            event.setGreen(Mth.lerp(gloom, event.getGreen(), DARK_GREEN));
            event.setBlue(Mth.lerp(gloom, event.getBlue(), DARK_BLUE));
        }
    }

    @SubscribeEvent
    static void onGui(RenderGuiEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (RUNNING.isEmpty() || minecraft.options.hideLightningFlash().get()) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float flash = strongest(minecraft.gameRenderer.getMainCamera().getPosition(), effect -> effect.flash(partialTick));
        if (flash > 0.01f) {
            event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(),
                    Math.round(Math.min(flash, 1) * 255) << 24 | 0xFFF4DC);
        }
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        RUNNING.clear();
    }

    private interface Measure {
        float of(WorldEffect effect);
    }

    private static float strongest(Vec3 eye, Measure measure) {
        float most = 0;
        for (WorldEffect effect : RUNNING) {
            float near = nearness(effect, eye);
            if (near > 0) {
                most = Math.max(most, measure.of(effect) * near);
            }
        }
        return most;
    }

    /** 1 at the centre of the effect, 0 at the end of its reach. */
    private static float nearness(WorldEffect effect, Vec3 eye) {
        return (float) Mth.clamp(1 - eye.distanceTo(effect.center()) / effect.reach(), 0, 1);
    }
}
