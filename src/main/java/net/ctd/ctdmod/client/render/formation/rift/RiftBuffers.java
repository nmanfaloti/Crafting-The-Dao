package net.ctd.ctdmod.client.render.formation.rift;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Gathers what the renderers of the game draw, to put it in the picture of a rift with the light of its world. */
final class RiftBuffers implements MultiBufferSource {
    private static final int BUFFER_SIZE = 1 << 12;
    private static final int LIGHT_TEXTURE = 2;
    /** Shines are drawn over an object that must already be there. */
    private static final Set<RenderType> LAST = Set.of(RenderType.armorEntityGlint(), RenderType.glint(),
            RenderType.glintTranslucent(), RenderType.entityGlint(), RenderType.entityGlintDirect());

    private final Map<RenderType, ByteBufferBuilder> memory = new HashMap<>();
    private final Map<RenderType, BufferBuilder> started = new LinkedHashMap<>();
    private RenderTarget target;
    private int light;

    /** @param light the picture of the light to use, or 0 for the one of the game */
    void begin(RenderTarget target, int light) {
        this.target = target;
        this.light = light;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        BufferBuilder buffer = started.get(type);
        if (buffer != null && !type.canConsolidateConsecutiveGeometry()) {
            started.remove(type);
            draw(type, buffer);
            buffer = null;
        }
        if (buffer == null) {
            buffer = new BufferBuilder(memory.computeIfAbsent(type, key -> new ByteBufferBuilder(BUFFER_SIZE)),
                    type.mode(), type.format());
            started.put(type, buffer);
        }
        return buffer;
    }

    void drawAll() {
        started.forEach((type, buffer) -> {
            if (!LAST.contains(type)) {
                draw(type, buffer);
            }
        });
        started.forEach((type, buffer) -> {
            if (LAST.contains(type)) {
                draw(type, buffer);
            }
        });
        started.clear();
    }

    private void draw(RenderType type, BufferBuilder buffer) {
        MeshData data = buffer.build();
        if (data == null) {
            return;
        }
        type.setupRenderState();
        target.bindWrite(false); // Some types go to another target
        if (light != 0) {
            RenderSystem.setShaderTexture(LIGHT_TEXTURE, light);
        }
        BufferUploader.drawWithShader(data);
        type.clearRenderState();
    }

    /** Forgets what was gathered, when something went wrong in the middle of it. */
    void discard() {
        started.clear();
        memory.values().forEach(ByteBufferBuilder::close);
        memory.clear();
    }
}
