package net.ctd.ctdmod.client.sect;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** A piece of an outfit that the graphics card keeps and bends by itself, with the {@code outfit} shader: only the pose is sent to it each time. */
final class OutfitBuffer implements AutoCloseable {
    static final VertexFormat FORMAT = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("UV0", VertexFormatElement.UV0).add("UV1", VertexFormatElement.UV1)
            .add("Normal", VertexFormatElement.NORMAL).padding(1).build();
    /** What points can follow, at most: as many as the shader has room for. */
    static final int MOST = 32;
    /** Three rows of four. */
    private static final int ROWS = 12;

    private static ShaderInstance shader;
    private static int bones;

    /** As the armour of the game: a little nearer than what it is on. */
    private static final class Type extends RenderType {
        private static final Function<ResourceLocation, RenderType> WORN = Util.memoize(texture -> create("ctdmod_outfit", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false,
                CompositeState.builder().setShaderState(new ShaderStateShard(() -> shader)).setTextureState(new TextureStateShard(texture, false, false)).setCullState(NO_CULL).setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY).setLayeringState(VIEW_OFFSET_Z_LAYERING).createCompositeState(false)));

        private Type() {
            super("", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private final VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);

    OutfitBuffer(OutfitMesh mesh) {
        try (ByteBufferBuilder bytes = new ByteBufferBuilder(Math.max(1, mesh.faces()) * 4 * FORMAT.getVertexSize())) {
            BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, FORMAT);
            mesh.write(builder);
            buffer.bind();
            buffer.upload(builder.buildOrThrow());
            VertexBuffer.unbind();
        }
    }

    /**
     * One of them on someone.
     *
     * @param bones where each thing it follows goes, from the camera: three rows of four for each
     * @param light packed, as the game does, and so is overlay
     * @param hair what its grey is painted with
     */
    record Drawing(OutfitBuffer mesh, ResourceLocation texture, float[] bones, float rightKnee, float leftKnee, int light, int overlay, int color, int hair) {
    }

    static boolean isReady() {
        return shader != null;
    }

    /** @param all those of the same texture next to each other */
    static void draw(List<Drawing> all) {
        if (all.isEmpty()) {
            return;
        }
        ResourceLocation texture = all.getFirst().texture;
        RenderType type = Type.WORN.apply(texture);
        type.setupRenderState();
        shader.setDefaultUniforms(VertexFormat.Mode.QUADS, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
        shader.apply();
        for (Drawing one : all) {
            if (!one.texture.equals(texture)) {
                texture = one.texture;
                RenderSystem.activeTexture(GL13.GL_TEXTURE0);
                RenderSystem.bindTexture(Minecraft.getInstance().getTextureManager().getTexture(texture).getId());
            }
            send("Knees", knees -> knees.set(one.rightKnee, one.leftKnee));
            send("Tint", tint -> paint(tint, one.color));
            send("Hair", hair -> paint(hair, one.hair));
            send("WorldLight", light -> light.set(one.light & 0xFFFF, one.light >> 16 & 0xFFFF));
            send("Overlay", overlay -> overlay.set(one.overlay & 0xFFFF, one.overlay >> 16 & 0xFFFF));
            // the game has no name for a list of uniforms
            GL20.glUniform4fv(bones, one.bones);
            one.mesh.buffer.bind();
            one.mesh.buffer.draw();
        }
        VertexBuffer.unbind();
        shader.clear();
        type.clearRenderState();
    }

    /** At once: the shader is already at work. */
    private static void send(String name, Consumer<Uniform> value) {
        Uniform uniform = shader.getUniform(name);
        if (uniform != null) {
            value.accept(uniform);
            uniform.upload();
        }
    }

    private static void paint(Uniform uniform, int color) {
        uniform.set(FastColor.ARGB32.red(color) / 255f, FastColor.ARGB32.green(color) / 255f, FastColor.ARGB32.blue(color) / 255f, FastColor.ARGB32.alpha(color) / 255f);
    }

    /** As the shader reads them. */
    static float[] rows(Matrix4f[] moves) {
        float[] rows = new float[ROWS * moves.length];
        for (int i = 0; i < moves.length; i++) {
            Matrix4f move = moves[i];
            int at = ROWS * i;
            rows[at] = move.m00();
            rows[at + 1] = move.m10();
            rows[at + 2] = move.m20();
            rows[at + 3] = move.m30();
            rows[at + 4] = move.m01();
            rows[at + 5] = move.m11();
            rows[at + 6] = move.m21();
            rows[at + 7] = move.m31();
            rows[at + 8] = move.m02();
            rows[at + 9] = move.m12();
            rows[at + 10] = move.m22();
            rows[at + 11] = move.m32();
        }
        return rows;
    }

    @Override
    public void close() {
        buffer.close();
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "outfit"), FORMAT), loaded -> {
                shader = loaded;
                bones = GL20.glGetUniformLocation(loaded.getId(), "Bones");
            });
        }
    }
}
