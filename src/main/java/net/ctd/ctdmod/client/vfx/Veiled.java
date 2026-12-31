package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** Draws the same, more or less seen: how much, from 0 to 1, depends on how high each point is. */
record Veiled(VertexConsumer out, Veil veil) implements VertexConsumer {
    interface Veil {
        float at(float y);
    }

    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        out.addVertex(x, y, z, Dessin.argb(color, veil.at(y)), u, v, overlay, light, nx, ny, nz);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        return out.addVertex(x, y, z);
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        return out.setColor(red, green, blue, alpha);
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        return out.setUv(u, v);
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return out.setUv1(u, v);
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        return out.setUv2(u, v);
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        return out.setNormal(x, y, z);
    }
}
