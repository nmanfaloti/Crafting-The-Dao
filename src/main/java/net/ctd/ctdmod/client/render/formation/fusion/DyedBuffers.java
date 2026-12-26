package net.ctd.ctdmod.client.render.formation.fusion;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;

/**
 * Changes the colours of a body while it is drawn.
 *
 * @param color what multiplies them, with its alpha
 */
record DyedBuffers(MultiBufferSource buffers, int color) implements MultiBufferSource {
    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return new Dyed(buffers.getBuffer(type), color);
    }

    /** Draws another picture over the whole body, in place of its own ones. */
    static MultiBufferSource covered(MultiBufferSource buffers, RenderType cover) {
        return type -> type.format() == DefaultVertexFormat.NEW_ENTITY ? buffers.getBuffer(cover) : Nothing.INSTANCE;
    }

    private record Dyed(VertexConsumer buffer, int dye) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            buffer.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            buffer.setColor(FastColor.ARGB32.multiply(dye, FastColor.ARGB32.color(alpha, red, green, blue)));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            buffer.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            buffer.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            buffer.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            buffer.setNormal(x, y, z);
            return this;
        }

        /** All at once: the game has a much faster way for it. */
        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
                float normalX, float normalY, float normalZ) {
            buffer.addVertex(x, y, z, FastColor.ARGB32.multiply(dye, color), u, v, overlay, light, normalX, normalY,
                    normalZ);
        }
    }

    /** Where to put what must not be drawn. */
    private enum Nothing implements VertexConsumer {
        INSTANCE;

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
}
