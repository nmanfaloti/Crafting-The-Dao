package net.ctd.ctdmod.client.fx;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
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
    /** Half the side of the box that darkens the sky, in blocks. */
    private static final float VEIL = 40;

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

    /** How dark the sky is, for what belongs to it but is drawn later: 0 to 1, towards {@link #dark}. */
    public static float gloom(Vec3 eyes, float partialTick) {
        return Math.min(1, strongest(eyes, effect -> effect.gloom(partialTick)));
    }

    public static Vector3f dark() {
        return new Vector3f(DARK_RED, DARK_GREEN, DARK_BLUE);
    }

    /** The sky itself has its own colour: without this only the horizon would get dark. */
    @SubscribeEvent
    static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || RUNNING.isEmpty()) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float gloom = gloom(event.getCamera().getPosition(), partialTick);
        if (gloom > 0.01f) {
            RenderType veil = RenderType.debugQuads();
            MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            VertexConsumer out = buffers.getBuffer(veil);
            for (Direction side : Direction.values()) {                     // a dark box round the eye, behind everything
                Vector3f middle = side.step().mul(VEIL);
                Vector3f u = side.getAxis() == Direction.Axis.Y ? new Vector3f(VEIL, 0, 0) : new Vector3f(0, VEIL, 0);
                Vector3f v = side.step().cross(u, new Vector3f());
                for (int corner = 0; corner < 4; corner++) {
                    int a = corner == 1 || corner == 2 ? 1 : -1;
                    int b = corner >= 2 ? 1 : -1;
                    out.addVertex(middle.x + u.x * a + v.x * b, middle.y + u.y * a + v.y * b, middle.z + u.z * a + v.z * b)
                            .setColor(DARK_RED, DARK_GREEN, DARK_BLUE, Math.min(1, gloom));
                }
            }
            buffers.endBatch(veil);
            // nothing is drawn yet but the sky: whatever depth the box left goes away
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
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
