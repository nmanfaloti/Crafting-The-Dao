package net.ctd.ctdmod.client.vfx;

import java.util.LinkedHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
    /**
     * Shapes, lights and holes each gather in a buffer of their own, and are drawn in one go, in this order: with a single
     * buffer, each change from one to another would be a drawing of its own, hundreds of them in a frame. The shapes hide
     * the lights behind them; the holes bend all the rest.
     */
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediateWithBuffers(
            Stream.of(Spirit.type(), Aura.type(), BlackHoleLens.type())
                    .collect(Collectors.toMap(Function.identity(), type -> new ByteBufferBuilder(type.bufferSize()), (a, b) -> a, LinkedHashMap::new)),
            new ByteBufferBuilder(SIZE));

    private LateBuffers() {
    }

    /** To use instead of the buffers given to a block entity renderer, for its {@link Aura}s. */
    public static MultiBufferSource get() {
        return BUFFERS;
    }

    static void flush() {
        BUFFERS.endBatch();
    }

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            Minecraft.getInstance().renderBuffers().bufferSource().endLastBatch();   // the last solid one may still be waiting
            flush();
        }
    }
}
