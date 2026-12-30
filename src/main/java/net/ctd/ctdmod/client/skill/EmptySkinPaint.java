package net.ctd.ctdmod.client.skill;

import java.io.IOException;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** Draws what someone looked like as a dry and empty skin, with the {@code empty_skin} shader. */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class EmptySkinPaint {
    /** Steps in a block, for the place told to the shader. */
    private static final float STEPS = 256;
    private static final int BUFFER = 1536;
    /** The corners of a face, one after the other. */
    private static final int CORNERS = 4;

    @Nullable
    private static ShaderInstance shader;

    private static final class Type extends RenderType {
        private static final Function<ResourceLocation, RenderType> SKIN = Util.memoize(texture -> create("ctdmod_empty_skin", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, BUFFER, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader))
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .createCompositeState(false)));

        private Type() {
            super("", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private EmptySkinPaint() {
    }

    @SubscribeEvent
    static void onShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "empty_skin"),
                DefaultVertexFormat.NEW_ENTITY), loaded -> shader = loaded);
    }

    /**
     * @param stack  where its feet are, not turned
     * @param yaw    where its body faces, in degrees
     * @param dust   how much of it is gone, 0 to 1
     * @param bright of the place, 0 to 1
     */
    static void draw(Likeness likeness, PoseStack stack, MultiBufferSource buffers, float yaw, float dust, float bright) {
        if (shader == null) {
            return;
        }
        Matrix4f local = new Matrix4f(stack.last().pose()).rotateY(-yaw * Mth.DEG_TO_RAD).invert();
        likeness.draw(stack.last(), type -> {
            ResourceLocation texture = texture(type);
            return texture == null ? TargetOutline.NOTHING : new Corners(buffers.getBuffer(Type.SKIN.apply(texture)), local, dust, bright, texture.getPath().contains("skin") || texture.getPath().contains("player"));
        }, 0);
    }

    /** That of a part of a body: what is not one has no outline. */
    @Nullable
    private static ResourceLocation texture(RenderType type) {
        return type.outline().isPresent() && type instanceof RenderType.CompositeRenderType composite ? composite.state.textureState.cutoutTexture().orElse(null) : null;
    }

    /** Tells the shader where each corner is, on the body and on its face, instead of how it is lit. */
    private static final class Corners implements VertexConsumer {
        private final VertexConsumer out;
        private final Matrix4f local;
        private final float dust;
        private final float bright;
        private final int eyes;
        private final Vector3f at = new Vector3f();
        private int corner;

        private Corners(VertexConsumer out, Matrix4f local, float dust, float bright, boolean eyes) {
            this.out = out;
            this.local = local;
            this.dust = dust;
            this.bright = bright;
            this.eyes = eyes ? 1 : 0;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            local.transformPosition(at.set(x, y, z));
            float across = corner == 1 || corner == 2 ? 1 : 0;
            float up = corner >= 2 ? 1 : 0;
            corner = (corner + 1) % CORNERS;
            out.addVertex(x, y, z).setColor(FastColor.ARGB32.colorFromFloat(bright, across, up, dust)).setUv1(Math.round(at.y * STEPS), eyes)
                    .setUv2(Math.round(at.x * STEPS), Math.round(at.z * STEPS));
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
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
            out.setNormal(x, y, z);
            return this;
        }
    }
}
