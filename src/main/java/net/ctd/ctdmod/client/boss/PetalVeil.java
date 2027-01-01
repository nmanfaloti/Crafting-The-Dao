package net.ctd.ctdmod.client.boss;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.vfx.SceneCopy;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionTransitionScreenEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** Petals, a wave, a torn screen: see {@link VeilLook}, hide everything from the eyes of the player; they are somewhere else once these are gone. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class PetalVeil {
    /** Ticks for them to be blown away, and the most they stay if nothing happens. */
    private static final int CLEARS = 26;
    private static final int WAITS = 60;
    private static final float TICKS = 20;

    private static final Map<String, ShaderInstance> SHADERS = new HashMap<>();
    private static VeilLook look = VeilLook.of(PlumSky.WORLD);
    /** Ticks before everything is covered, or 0 if none falls. */
    private static int falls;
    private static int age;
    /** Ticks since they began to go. */
    private static int cleared = CLEARS;
    private static Level before;

    private PetalVeil() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path);
    }

    /** @param ticks before nothing else is seen @param world whose passage it is */
    public static void fall(int ticks, ResourceKey<Level> world) {
        Minecraft minecraft = Minecraft.getInstance();
        look = VeilLook.of(world);
        falls = Math.max(1, ticks);
        age = 0;
        cleared = 0;
        before = minecraft.level;
        play(look.comes());
        play(VeilLook.Cry.WIND);
    }

    private static void play(VeilLook.Cry cry) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && cry.volume() > 0) {
            minecraft.player.playSound(cry.sound(), cry.volume(), cry.pitch());
        }
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (falls == 0 || minecraft.isPaused()) {
            return;
        }
        age++;
        boolean elsewhere = minecraft.level != before && minecraft.screen == null;
        if (age > falls && (elsewhere || cleared > 0 || age > falls + WAITS)) {
            if (++cleared == 1) {
                play(look.goes());
            } else if (cleared >= CLEARS) {
                falls = 0;
                before = null;
            }
        }
    }

    private static float cover(float partialTick) {
        return falls == 0 ? 0 : cleared > 0 ? 1 - Mth.clamp((cleared + partialTick) / CLEARS, 0, 1) : Mth.clamp((age + partialTick) / falls, 0, 1);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        float cover = cover(delta.getGameTimeDeltaPartialTick(false));
        if (cover > 0) {
            paint(graphics, look, cover, cleared > 0);
        }
    }

    private static void paint(GuiGraphics graphics, VeilLook look, float cover, boolean leaving) {
        ShaderInstance shader = SHADERS.get(look.shader());
        if (shader == null) {
            return;
        }
        graphics.flush();
        shader.safeGetUniform("Time").set((System.nanoTime() / 1_000_000L % 1_000_000L) / 1000f);
        shader.safeGetUniform("Cover").set(cover);
        shader.safeGetUniform("Wide").set((float) graphics.guiWidth() / graphics.guiHeight());
        shader.safeGetUniform("Leaving").set(leaving ? 1f : 0f);
        look.tones().accept(shader);
        RenderSystem.setShaderTexture(0, SceneCopy.take());
        RenderSystem.setShader(() -> shader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder all = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        all.addVertex(pose, 0, graphics.guiHeight(), 0).setUv(0, 1);
        all.addVertex(pose, graphics.guiWidth(), graphics.guiHeight(), 0).setUv(1, 1);
        all.addVertex(pose, graphics.guiWidth(), 0, 0).setUv(1, 0);
        all.addVertex(pose, 0, 0, 0).setUv(0, 0);
        BufferUploader.drawWithShader(all.buildOrThrow());
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        look.solid().paint((float) graphics.guiWidth() / graphics.guiHeight(), cover, leaving);
    }

    /** While the other world is loaded: petals, rather than the dirt of the game. */
    private static final class Between extends ReceivingLevelScreen {
        private final VeilLook look;

        private Between(BooleanSupplier isLoaded, Reason reason, VeilLook look) {
            super(isLoaded, reason);
            this.look = look;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, float partialTick) {
            paint(graphics, look, 1, false);
        }

        @Override
        public void renderBackground(GuiGraphics graphics, int x, int y, float partialTick) {
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onShaders(RegisterShadersEvent event) throws IOException {
            for (String name : VeilLook.ALL.values().stream().map(VeilLook::shader).distinct().toList()) {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), id(name), DefaultVertexFormat.POSITION_TEX), loaded -> SHADERS.put(name, loaded));
            }
        }

        @SubscribeEvent
        static void onLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(id("petal_veil"), PetalVeil::render);
        }

        @SubscribeEvent
        static void onScreens(RegisterDimensionTransitionScreenEvent event) {
            VeilLook.ALL.forEach((world, look) -> {
                event.registerIncomingEffect(world, (loaded, reason) -> new Between(loaded, reason, look));
                event.registerOutgoingEffect(world, (loaded, reason) -> new Between(loaded, reason, look));
            });
        }
    }
}
