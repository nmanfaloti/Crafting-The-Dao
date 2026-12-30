package net.ctd.ctdmod.client.mesh;

import java.util.function.Consumer;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;

/**
 * A mesh sent once to the graphics card, which then places and lights it by itself (shader {@code mesh}). Sending the
 * thousands of points of a cauldron again for each frame took several milliseconds.
 */
public final class MeshBuffer implements AutoCloseable {
    public static final VertexFormat FORMAT = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("UV0", VertexFormatElement.UV0)
            .add("Normal", VertexFormatElement.NORMAL)
            .padding(1)
            .build();

    private final VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);

    MeshBuffer(Mesh mesh) {
        try (ByteBufferBuilder bytes = new ByteBufferBuilder(mesh.vertexCount() * FORMAT.getVertexSize())) {
            BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, FORMAT);
            mesh.write(builder);
            buffer.bind();
            buffer.upload(builder.buildOrThrow());
            VertexBuffer.unbind();
        }
    }

    /** @param type with the {@code mesh} shader */
    void draw(RenderType type, Matrix4f place, int light, Heat heat) {
        draw(type, place, shader -> {
            shader.safeGetUniform("WorldLight").set(light & 0xFFFF, light >> 16 & 0xFFFF);
            shader.safeGetUniform("Heat").set((heat.rgb() >> 16 & 0xFF) / 255f, (heat.rgb() >> 8 & 0xFF) / 255f, (heat.rgb() & 0xFF) / 255f,
                    heat.strength());
            shader.safeGetUniform("HeatHeight").set(heat.height());
        });
    }

    /** @param type of {@link #FORMAT}, whose shader knows where it is by {@code PlaceMat} @param values what else its shader wants to know */
    public void draw(RenderType type, Matrix4f place, Consumer<ShaderInstance> values) {
        type.setupRenderState();
        ShaderInstance shader = RenderSystem.getShader();
        shader.safeGetUniform("PlaceMat").set(place);
        values.accept(shader);
        buffer.bind();
        buffer.drawWithShader(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(place), RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        type.clearRenderState();
    }

    @Override
    public void close() {
        buffer.close();
    }
}
