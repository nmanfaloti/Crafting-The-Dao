package net.ctd.ctdmod.client.season;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.season.StarRain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;

/** The sky of the nights when stars rain: a river of stars, and streaks that all come from the same place. Added over the usual one. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class StarSky {
    private static final float SKY = 10;
    /** How much of it comes in a tick. */
    private static final float COMES = 0.01f;
    private static final float TICKS = 20;
    /** The time of the shader starts again after this many ticks, for it to stay precise. */
    private static final int LOOP = 72_000;

    private static ShaderInstance shader;
    private static float shown;
    private static float shownBefore;

    private StarSky() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            shown = 0;
            shownBefore = 0;
        } else if (!minecraft.isPaused()) {
            shownBefore = shown;
            shown = Mth.clamp(shown + (StarRain.isOver(minecraft.level) ? COMES : -COMES), 0, 1);
        }
    }

    @SubscribeEvent
    static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || shader == null || shown <= 0) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        // The game has not turned the world to the camera yet
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        shader.safeGetUniform("Seconds").set((Minecraft.getInstance().level.getGameTime() % LOOP + partialTick) / TICKS);
        shader.safeGetUniform("Shown").set(Mth.lerp(partialTick, shownBefore, shown));
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, Aura.NOISE);
        BufferBuilder box = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int corner = 0; corner < 4; corner++) {
                    float a = corner == 1 || corner == 2 ? SKY : -SKY;
                    float b = corner >= 2 ? SKY : -SKY;
                    float c = side * SKY;
                    box.addVertex(axis == 0 ? c : a, axis == 1 ? c : axis == 0 ? a : b, axis == 2 ? c : b);
                }
            }
        }
        BufferUploader.drawWithShader(box.buildOrThrow());
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    public static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "star_rain"), DefaultVertexFormat.POSITION), loaded -> shader = loaded);
        } catch (IOException e) {
            throw new IllegalStateException("star_rain", e);
        }
    }
}
