package net.ctd.ctdmod.client.skill;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** How a soul out of its body sees the world: pale and cold, with mist at the edges, and the living edged with light. Never through a wall. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class SoulSight {
    /** Each tick: it comes and goes softly. */
    private static final float OPENS = 0.1f;
    /** The living are drawn once more each: only so many, and not farther than this, in blocks. */
    private static final int MOST = 16;
    private static final double FAR = 32;

    @Nullable
    private static ShaderInstance shader;
    /** The image before it changes. */
    @Nullable
    private static RenderTarget before;
    private static float open;
    private static float openO;

    private SoulSight() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        openO = open;
        open = Mth.clamp(open + (SoulFlight.isAway() ? OPENS : -OPENS), 0, 1);
    }

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        if (open <= 0 && openO <= 0) {
            return;
        }
        float seen = Mth.lerp(event.getPartialTick().getGameTimeDeltaPartialTick(false), openO, open);
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            living(event, seen);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && shader != null) {
            screen(seen);
        }
    }

    private static void living(RenderLevelStageEvent event, float seen) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        List<LivingEntity> near = new ArrayList<>();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity body && body != minecraft.player && !(body instanceof ArmorStand) && !(body == event.getCamera().getEntity())
                    && body.position().closerThan(event.getCamera().getPosition(), FAR) && event.getFrustum().isVisible(body.getBoundingBoxForCulling())) {
                near.add(body);
            }
        }
        near.sort(Comparator.comparingDouble(body -> body.distanceToSqr(event.getCamera().getPosition())));
        for (LivingEntity body : near.subList(0, Math.min(MOST, near.size()))) {
            float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(!minecraft.level.tickRateManager().isEntityFrozen(body));
            BodyLight.on(body, 0, partialTick, BodyLight.Skin.RIM, 1, 0, seen);
        }
    }

    private static void screen(float seen) {
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget screen = minecraft.getMainRenderTarget();
        before = TargetOutline.fit(before, screen);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, screen.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, before.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, screen.width, screen.height, 0, 0, before.width, before.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        screen.bindWrite(false);
        shader.safeGetUniform("Seen").set(seen);
        shader.safeGetUniform("Wave").set(minecraft.options.screenEffectScale().get().floatValue());
        shader.safeGetUniform("Aspect").set((float) screen.width / screen.height);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, before.getColorTextureId());
        BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        quad.addVertex(-1, -1, 0);
        quad.addVertex(1, -1, 0);
        quad.addVertex(1, 1, 0);
        quad.addVertex(-1, 1, 0);
        BufferUploader.drawWithShader(quad.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Shaders {
        private Shaders() {
        }

        @SubscribeEvent
        static void onRegister(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "soul_sight"), DefaultVertexFormat.POSITION),
                    loaded -> shader = loaded);
        }
    }
}
