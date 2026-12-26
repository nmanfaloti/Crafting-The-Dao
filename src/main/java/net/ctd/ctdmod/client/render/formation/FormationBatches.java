package net.ctd.ctdmod.client.render.formation;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Sends the cores, flags and corner runes of all the formations to the graphics card together. The game would send each
 * of them alone, which takes much longer than drawing it. The circles and domes, made of light, go over them.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class FormationBatches {
    /** In the order they are drawn: a light goes over its cloth. */
    private static final List<RenderType> TYPES = Stream.of(FormationCoreRenderer.TYPES, FormationFlagRenderer.TYPES,
            FormationRuneRenderer.TYPES).flatMap(List::stream).toList();
    /** What draws the circles and domes of this frame. */
    private static final List<Runnable> LIGHTS = new ArrayList<>();

    private FormationBatches() {}

    public static void register(RegisterRenderBuffersEvent event) {
        TYPES.forEach(event::registerRenderBuffer);
    }

    /** Before the rifts, which hide what is behind them. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            TYPES.forEach(buffers::endBatch);
            LIGHTS.forEach(Runnable::run);
            LIGHTS.clear();
            buffers.endLastBatch();
        }
    }

    /** Draws a circle once all that is solid is there. At once in other buffers, such as those of a rift. */
    static void drawLight(MultiBufferSource buffers, Runnable light) {
        if (buffers == Minecraft.getInstance().renderBuffers().bufferSource()) {
            LIGHTS.add(light);
        } else {
            light.run();
        }
    }
}
