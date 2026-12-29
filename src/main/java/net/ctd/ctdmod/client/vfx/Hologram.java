package net.ctd.ctdmod.client.vfx;

import java.io.IOException;
import java.util.function.Consumer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/**
 * Someone as they are, with their skin, their clothes and their weapon, in any pose, place and size, made of light. They are
 * drawn as usual on a picture of their own, that the shader {@code hologram} then lays over the screen.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class Hologram {
    private static final float NO_FOG = Float.MAX_VALUE;

    private static ShaderInstance shader;
    private static RenderTarget picture;
    private static boolean drawing;

    private Hologram() {
    }

    public static boolean isDrawing() {
        return drawing;
    }

    /** @param stack at their feet, turned as someone who looks towards -z, and already at their size */
    public static void draw(LivingEntity body, BodyPose pose, PoseStack stack, int rgb, float shown) {
        draw(() -> CombatAnimator.impose(body, pose, () -> body(body, stack)), rgb, shown, false, 2);
    }

    /**
     * Anything, made of steam: it wavers, and wisps run up through it.
     *
     * @param painter draws it as usual
     * @param front   how high on the screen it has taken shape, from -1 to 1; more than that for all of it
     */
    public static void steam(Consumer<MultiBufferSource> painter, int rgb, float shown, float front) {
        draw(() -> {
            MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            painter.accept(buffers);
            buffers.endBatch();
        }, rgb, shown, true, front);
    }

    private static void draw(Runnable painter, int rgb, float shown, boolean isSteam, float front) {
        if (shader == null || shown <= 0.01f || drawing) {
            return;
        }
        RenderTarget screen = Minecraft.getInstance().getMainRenderTarget();
        prepare(screen);
        float fog = RenderSystem.getShaderFogStart();
        RenderSystem.setShaderFogStart(NO_FOG);
        drawing = true;
        try {
            painter.run();
        } finally {
            drawing = false;
            RenderSystem.setShaderFogStart(fog);
            screen.bindWrite(false);
        }
        lay(rgb, shown, isSteam, front);
    }

    /** As large as the screen, empty, but with the depth of the world: what stands before them hides them. */
    private static void prepare(RenderTarget screen) {
        if (picture == null) {
            picture = new TextureTarget(screen.width, screen.height, true, Minecraft.ON_OSX);
            picture.setClearColor(0, 0, 0, 0);
        } else if (picture.width != screen.width || picture.height != screen.height) {
            picture.resize(screen.width, screen.height, Minecraft.ON_OSX);
        }
        RenderSystem.depthMask(true);
        picture.clear(Minecraft.ON_OSX);
        picture.copyDepthFrom(screen);
        picture.bindWrite(false);
        RenderSystem.enableDepthTest();
    }

    private static void body(LivingEntity body, PoseStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        EntityRenderer<? super LivingEntity> renderer = minecraft.getEntityRenderDispatcher().getRenderer(body);
        float partialTick = minecraft.getTimer().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        stack.pushPose();
        // the way they really look does not matter
        stack.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, body.yBodyRotO, body.yBodyRot) - 180));
        renderer.render(body, body.getYRot(), partialTick, stack, buffers, LightTexture.FULL_BRIGHT);
        stack.popPose();
        buffers.endBatch();
    }

    private static void lay(int rgb, float shown, boolean isSteam, float front) {
        shader.safeGetUniform("Tint").set(FastColor.ARGB32.red(rgb) / 255f, FastColor.ARGB32.green(rgb) / 255f, FastColor.ARGB32.blue(rgb) / 255f);
        shader.safeGetUniform("Shown").set(shown);
        shader.safeGetUniform("Steam").set(isSteam ? 1f : 0f);
        shader.safeGetUniform("Front").set(front);
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, picture.getColorTextureId());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        BufferBuilder all = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        all.addVertex(-1, -1, 0);
        all.addVertex(1, -1, 0);
        all.addVertex(1, 1, 0);
        all.addVertex(-1, 1, 0);
        BufferUploader.drawWithShader(all.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    @SubscribeEvent
    static void onName(RenderNameTagEvent event) {
        if (drawing) {
            event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "hologram"), DefaultVertexFormat.POSITION),
                    loaded -> shader = loaded);
        }
    }
}
