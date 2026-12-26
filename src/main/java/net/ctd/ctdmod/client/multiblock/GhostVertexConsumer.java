package net.ctd.ctdmod.client.multiblock;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.FastColor;

/** Passes vertices on with their colour tinted and made see-through (hologram blocks). */
public final class GhostVertexConsumer implements VertexConsumer {
    private final VertexConsumer delegate;
    private final float red;
    private final float green;
    private final float blue;
    private final float alpha;

    public GhostVertexConsumer(VertexConsumer delegate, float red, float green, float blue, float alpha) {
        this.delegate = delegate;
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = alpha;
    }

    /** All at once: the game has a much faster way for it. */
    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
            float normalX, float normalY, float normalZ) {
        int tinted = FastColor.ARGB32.color(Math.round(FastColor.ARGB32.alpha(color) * alpha),
                Math.round(FastColor.ARGB32.red(color) * red), Math.round(FastColor.ARGB32.green(color) * green),
                Math.round(FastColor.ARGB32.blue(color) * blue));
        delegate.addVertex(x, y, z, tinted, u, v, overlay, light, normalX, normalY, normalZ);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        delegate.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        delegate.setColor(Math.round(r * red), Math.round(g * green), Math.round(b * blue), Math.round(a * alpha));
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        delegate.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        delegate.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        delegate.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        delegate.setNormal(x, y, z);
        return this;
    }
}
