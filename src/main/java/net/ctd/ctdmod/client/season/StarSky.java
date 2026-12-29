package net.ctd.ctdmod.client.season;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.ctd.ctdmod.CTDMod;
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

/** The sky of the nights when stars rain: a river of stars, and streaks that all come from the same place. Added over the usual one. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class StarSky {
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
        shader.safeGetUniform("Seconds").set((Minecraft.getInstance().level.getGameTime() % LOOP + partialTick) / TICKS);
        shader.safeGetUniform("Shown").set(Mth.lerp(partialTick, shownBefore, shown));
        SkyDome.draw(event.getModelViewMatrix(), shader, GlStateManager.DestFactor.ONE);
    }

    public static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "star_rain"), DefaultVertexFormat.POSITION), loaded -> shader = loaded);
        } catch (IOException e) {
            throw new IllegalStateException("star_rain", e);
        }
    }
}
