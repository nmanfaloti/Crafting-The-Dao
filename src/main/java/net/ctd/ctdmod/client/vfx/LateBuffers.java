package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Holds what block entities draw as light until every solid one is drawn. Light leaves no depth behind it: drawn at
 * once, it would be painted over by any block entity that comes later, even one standing behind it.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class LateBuffers {
    private static final int SIZE = 1536;
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new ByteBufferBuilder(SIZE));

    private LateBuffers() {
    }

    /** To use instead of the buffers given to a block entity renderer, for its {@link Aura}s. */
    public static MultiBufferSource get() {
        return BUFFERS;
    }

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            Minecraft.getInstance().renderBuffers().bufferSource().endLastBatch();   // the last solid one may still be waiting
            BUFFERS.endBatch();
        }
    }
}
