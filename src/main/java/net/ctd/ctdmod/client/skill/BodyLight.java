package net.ctd.ctdmod.client.skill;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.vfx.LateScene;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/**
 * Light that lies on a body, whoever it is: the game draws it once more, and all its corners go to the {@code body_light} shader. So it
 * bends, walks and wears what the body does. To be drawn once the world is.
 */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BodyLight {
    /** The order is the number the shader knows them by. */
    enum Skin {
        /** Veins of life, that a wave lights from the feet up. */
        LIFE,
        /** Gold signs that turn around the body. */
        SEAL,
        /** Black ink that hides it. The second number eats holes in it. */
        INK,
        /** A soul, clear and cold. The second number makes its feet vanish. */
        SOUL,
        /** Only its rim. */
        RIM,
        /** The Qi of an herb, that runs under the skin. The second number is its hue. */
        SAP
    }

    /** How far from the body, in blocks. */
    private static final float OFF = 0.016f;
    /** Steps in a block, for the place told to the shader. */
    private static final float STEPS = 256;
    private static final int BUFFER = 1536;

    @Nullable
    private static ShaderInstance shader;
    @Nullable
    private static MultiBufferSource.BufferSource buffers;

    private static final class Type extends RenderType {
        /** First how far it is, so that clothes over a body do not shine twice. */
        private static final Function<ResourceLocation, RenderType> DEPTH = Util.memoize(texture -> create("ctdmod_body_light_depth", texture, DEPTH_WRITE));
        private static final Function<ResourceLocation, RenderType> LIGHT = Util.memoize(texture -> create("ctdmod_body_light", texture, COLOR_WRITE));

        private Type() {
            super("", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }

        private static RenderType create(String name, ResourceLocation texture, WriteMaskStateShard writes) {
            return create(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, BUFFER, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> shader))
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setCullState(NO_CULL)
                    .setWriteMaskState(writes)
                    .setTransparencyState(new TransparencyStateShard(name, () -> {
                        RenderSystem.enableBlend();
                        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                    }, () -> {
                        RenderSystem.disableBlend();
                        RenderSystem.defaultBlendFunc();
                    }))
                    .createCompositeState(false));
        }
    }

    private BodyLight() {
    }

    @SubscribeEvent
    static void onShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "body_light"),
                DefaultVertexFormat.NEW_ENTITY), loaded -> shader = loaded);
    }

    /** What draws a body, in the pose and with the buffers it is given. */
    private interface Drawing {
        void draw(PoseStack stack, MultiBufferSource into);
    }

    /**
     * On someone.
     *
     * @param lift     how far above them, in blocks
     * @param grown    how much of it there is from the feet up, 0 to 1
     * @param second   see {@link Skin}
     * @param strength 0 to 1
     */
    static void on(LivingEntity body, float lift, float partialTick, Skin skin, float grown, float second, float strength) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        // nobody sees their own body from inside
        if (body.isInvisible() || body.isRemoved() || body == camera.getEntity() && !camera.isDetached()) {
            return;
        }
        EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
        Vec3 at = body.getPosition(partialTick).subtract(camera.getPosition()).add(renderer.getRenderOffset(body, partialTick)).add(0, lift, 0);
        PoseStack stack = new PoseStack();
        stack.translate(at.x, at.y, at.z);
        Matrix4f frame = new Matrix4f(stack.last().pose()).rotateY(-Mth.rotLerp(partialTick, body.yBodyRotO, body.yBodyRot) * Mth.DEG_TO_RAD);
        draw(stack, frame, body.getBbHeight(), skin, grown, second, strength, (pose, into) ->
                renderer.render(body, Mth.rotLerp(partialTick, body.yRotO, body.getYRot()), partialTick, pose, into, LightTexture.FULL_BRIGHT));
    }

    /** The Qi of an herb of this colour, on someone. */
    public static void on(LivingEntity body, float partialTick, int rgb, float grown, float strength) {
        float[] hue = java.awt.Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
        on(body, 0, partialTick, Skin.SAP, grown, hue[0], strength);
    }

    /** On what someone looked like. @param stack where their feet are, from the eye */
    static void on(Likeness likeness, PoseStack stack, float high, Skin skin, float grown, float second, float strength) {
        draw(stack, stack.last().pose(), high, skin, grown, second, strength, (pose, into) -> likeness.draw(pose.last(), into, LightTexture.FULL_BRIGHT));
    }

    private static void draw(PoseStack stack, Matrix4f frame, float high, Skin skin, float grown, float second, float strength, Drawing drawing) {
        if (shader == null || strength < 0.004f || grown <= 0) {
            return;
        }
        if (buffers == null) {
            buffers = MultiBufferSource.immediate(new ByteBufferBuilder(BUFFER));
        }
        Matrix4f local = new Matrix4f(frame).invert();
        // the auras of a body must not be drawn twice
        LateScene.without(() -> {
            for (Function<ResourceLocation, RenderType> pass : List.of(Type.DEPTH, Type.LIGHT)) {
                drawing.draw(stack, type -> texture(type).<VertexConsumer>map(texture ->
                        new Corners(buffers.getBuffer(pass.apply(texture)), local, high, skin, grown, second, strength)).orElse(TargetOutline.NOTHING));
                buffers.endBatch();
            }
        });
    }

    /** That of a part of a body: what is not one has no outline. */
    private static Optional<ResourceLocation> texture(RenderType type) {
        return type.outline().isPresent() && type instanceof RenderType.CompositeRenderType composite ? composite.state.textureState.cutoutTexture() : Optional.empty();
    }

    /** On an arm that the player sees with their own eyes. */
    static void onArm(PoseStack stack, MultiBufferSource into, ModelPart arm, ResourceLocation texture, Skin skin, float grown, float strength) {
        if (shader != null && strength > 0.004f) {
            Matrix4f local = new Matrix4f(stack.last().pose()).invert();
            arm.render(stack, new Corners(into.getBuffer(Type.LIGHT.apply(texture)), local, 1, skin, grown, 0, strength), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    /** Tells the shader where each corner is on the body, instead of how it is lit. */
    private static final class Corners implements VertexConsumer {
        private final VertexConsumer out;
        private final Matrix4f local;
        private final float high;
        private final Skin skin;
        private final float grown;
        private final float second;
        private final float strength;
        private final Vector3f at = new Vector3f();

        private Corners(VertexConsumer out, Matrix4f local, float high, Skin skin, float grown, float second, float strength) {
            this.out = out;
            this.local = local;
            this.high = high;
            this.skin = skin;
            this.grown = Mth.clamp(grown, 0, 1);
            this.second = Mth.clamp(second, 0, 1);
            this.strength = Mth.clamp(strength, 0, 1);
        }

        private Vector3f place(float x, float y, float z) {
            return local.transformPosition(at.set(x, y, z));
        }

        private int told(float up) {
            return FastColor.ARGB32.colorFromFloat(strength, grown, second, Mth.clamp(up / high, 0, 1));
        }

        /** All that the parts of a model give, at once: it can then stand a little off the body. */
        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            place(x, y, z);
            out.addVertex(x + nx * OFF, y + ny * OFF, z + nz * OFF).setColor(told(at.y)).setUv(u, v).setUv1(Math.round(at.y * STEPS), skin.ordinal())
                    .setUv2(Math.round(at.x * STEPS), Math.round(at.z * STEPS)).setNormal(nx, ny, nz);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            place(x, y, z);
            out.addVertex(x, y, z).setColor(told(at.y)).setUv1(Math.round(at.y * STEPS), skin.ordinal())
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
