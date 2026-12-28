package net.ctd.ctdmod.client.skill;

import java.io.IOException;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.effect.FlyingSword;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** A thin pale line around whom the sword of this player is after. They alone see it, and never through a wall. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class TargetOutline {
    /** A creature may hold its arms this far out of its box, in blocks. */
    private static final double ARMS = 1;
    /** Room for the light of the line, in pixels. */
    private static final float LIGHT = 8;
    private static final int BUFFER = 1536;
    /** What is not part of a body leaves no trace. */
    static final VertexConsumer NOTHING = new Nothing();

    @Nullable
    private static FlyingSword sword;
    @Nullable
    private static ShaderInstance shader;
    /** The target alone, and how far everything else is. */
    @Nullable
    private static RenderTarget shape;
    @Nullable
    private static RenderTarget scene;
    @Nullable
    private static MultiBufferSource.BufferSource buffers;

    private TargetOutline() {
    }

    /** At each tick of a sword, on the client. */
    static void follow(FlyingSword flies) {
        if (Minecraft.getInstance().player != null && flies.owner() == Minecraft.getInstance().player.getId()) {
            sword = flies;
        }
    }

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        if (sword == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (sword.isRemoved() || sword.level() != minecraft.level || sword.state() != FlyingSword.State.FLIES) {
            sword = null;
            return;
        }
        LivingEntity target = sword.target();
        if (target == null || shader == null || target == event.getCamera().getEntity() || !event.getFrustum().isVisible(target.getBoundingBoxForCulling().inflate(ARMS))) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(!minecraft.level.tickRateManager().isEntityFrozen(target));
        Vec3 at = target.getPosition(partialTick).subtract(event.getCamera().getPosition());
        RenderTarget screen = minecraft.getMainRenderTarget();
        shape = fit(shape, screen);
        scene = fit(scene, screen);
        scene.copyDepthFrom(screen);
        shape.clear(Minecraft.ON_OSX);
        shape.bindWrite(false);
        body(target, at, partialTick, event.getPoseStack());
        screen.bindWrite(false);
        line(screen, bounds(target.getBoundingBox().move(at.subtract(target.position())).inflate(ARMS), new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix()), screen));
    }

    /** One as large as the screen. */
    static RenderTarget fit(@Nullable RenderTarget target, RenderTarget screen) {
        if (target == null) {
            return new TextureTarget(screen.width, screen.height, true, Minecraft.ON_OSX);
        }
        if (target.width != screen.width || target.height != screen.height) {
            target.resize(screen.width, screen.height, Minecraft.ON_OSX);
        }
        return target;
    }

    /** Draws the target again, without its shadow, its name or its fire. */
    private static void body(LivingEntity target, Vec3 at, float partialTick, PoseStack pose) {
        if (buffers == null) {
            buffers = MultiBufferSource.immediate(new ByteBufferBuilder(BUFFER));
        }
        EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(target);
        Vec3 from = at.add(renderer.getRenderOffset(target, partialTick));
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        renderer.render(target, Mth.lerp(partialTick, target.yRotO, target.getYRot()), partialTick, pose,
                type -> type.outline().isPresent() ? buffers.getBuffer(type) : NOTHING, LightTexture.FULL_BRIGHT);
        pose.popPose();
        buffers.endBatch();
    }

    /** The part of the screen that a box covers, from -1 to 1: left, bottom, right, top. */
    private static Vector4f bounds(AABB box, Matrix4f view, RenderTarget screen) {
        Vector4f bounds = new Vector4f(1, 1, -1, -1);
        for (int corner = 0; corner < 8; corner++) {
            Vector4f at = view.transform(new Vector4f((float) ((corner & 1) == 0 ? box.minX : box.maxX), (float) ((corner & 2) == 0 ? box.minY : box.maxY),
                    (float) ((corner & 4) == 0 ? box.minZ : box.maxZ), 1));
            if (at.w <= 0) {
                // it goes on behind the eyes
                return new Vector4f(-1, -1, 1, 1);
            }
            bounds.set(Math.min(bounds.x, at.x / at.w), Math.min(bounds.y, at.y / at.w), Math.max(bounds.z, at.x / at.w), Math.max(bounds.w, at.y / at.w));
        }
        float x = 2 * LIGHT / screen.width;
        float y = 2 * LIGHT / screen.height;
        return new Vector4f(Math.max(-1, bounds.x - x), Math.max(-1, bounds.y - y), Math.min(1, bounds.z + x), Math.min(1, bounds.w + y));
    }

    private static void line(RenderTarget screen, Vector4f bounds) {
        if (bounds.x >= bounds.z || bounds.y >= bounds.w) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, shape.getDepthTextureId());
        RenderSystem.setShaderTexture(1, scene.getDepthTextureId());
        BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        quad.addVertex(bounds.x, bounds.y, 0);
        quad.addVertex(bounds.z, bounds.y, 0);
        quad.addVertex(bounds.z, bounds.w, 0);
        quad.addVertex(bounds.x, bounds.w, 0);
        BufferUploader.drawWithShader(quad.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static final class Nothing implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Shaders {
        private Shaders() {
        }

        @SubscribeEvent
        static void onRegister(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "target_outline"), DefaultVertexFormat.POSITION),
                    loaded -> shader = loaded);
        }
    }
}
