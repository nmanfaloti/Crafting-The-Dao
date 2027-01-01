package net.ctd.ctdmod.client.sect;

import java.io.IOException;
import java.util.function.Function;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL20;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.blaze3d.vertex.VertexSorting;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.render.formation.rift.ShaderPacks;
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
    private static final float[] BONES = new float[ROWS * MOST];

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

    /** Whether what is drawn now can be: in the world, as the game draws it by itself. */
    static boolean canDraw() {
        return shader != null && !ShaderPacks.isInUse() && RenderSystem.getVertexSorting() != VertexSorting.ORTHOGRAPHIC_Z;
    }

    /** At once. @param moves where each thing it follows goes, from the camera */
    void draw(ResourceLocation texture, Matrix4f[] moves, float rightKnee, float leftKnee, int light, int overlay, int color, int hair) {
        RenderType type = Type.WORN.apply(texture);
        type.setupRenderState();
        shader.safeGetUniform("Knees").set(rightKnee, leftKnee);
        paint("Tint", color);
        paint("Hair", hair);
        shader.safeGetUniform("WorldLight").set(light & 0xFFFF, light >> 16 & 0xFFFF);
        shader.safeGetUniform("Overlay").set(overlay & 0xFFFF, overlay >> 16 & 0xFFFF);
        shader.setDefaultUniforms(VertexFormat.Mode.QUADS, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
        buffer.bind();
        shader.apply();
        // the game has no name for a list of uniforms
        for (int i = 0; i < moves.length; i++) {
            rows(moves[i], ROWS * i);
        }
        GL20.glUniform4fv(bones, BONES);
        buffer.draw();
        shader.clear();
        VertexBuffer.unbind();
        type.clearRenderState();
    }

    private static void paint(String name, int color) {
        shader.safeGetUniform(name).set(FastColor.ARGB32.red(color) / 255f, FastColor.ARGB32.green(color) / 255f, FastColor.ARGB32.blue(color) / 255f, FastColor.ARGB32.alpha(color) / 255f);
    }

    private static void rows(Matrix4f move, int at) {
        BONES[at] = move.m00();
        BONES[at + 1] = move.m10();
        BONES[at + 2] = move.m20();
        BONES[at + 3] = move.m30();
        BONES[at + 4] = move.m01();
        BONES[at + 5] = move.m11();
        BONES[at + 6] = move.m21();
        BONES[at + 7] = move.m31();
        BONES[at + 8] = move.m02();
        BONES[at + 9] = move.m12();
        BONES[at + 10] = move.m22();
        BONES[at + 11] = move.m32();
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
