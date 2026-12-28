package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * What must be drawn once the whole world is, clouds and water included. Light leaves no depth behind it: anything drawn
 * after it would be painted over it, even what stands behind.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class LateScene {
    private record Waiting(PoseStack pose, BiConsumer<PoseStack, MultiBufferSource> drawing) {
    }

    private static final List<Waiting> WAITING = new ArrayList<>();

    private static boolean closed;

    private LateScene() {
    }

    /** Draws something of which nothing is kept for the end of the frame. */
    public static void without(Runnable drawing) {
        boolean before = closed;
        closed = true;
        try {
            drawing.run();
        } finally {
            closed = before;
        }
    }

    /** Draws this at the end of the frame, from the place where {@code pose} is now. */
    public static void add(PoseStack pose, BiConsumer<PoseStack, MultiBufferSource> drawing) {
        if (closed) {
            return;
        }
        PoseStack kept = new PoseStack();
        kept.last().pose().set(pose.last().pose());
        kept.last().normal().set(pose.last().normal());
        WAITING.add(new Waiting(kept, drawing));
    }

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER && !WAITING.isEmpty()) {
            WAITING.forEach(one -> one.drawing.accept(one.pose, LateBuffers.get()));
            WAITING.clear();
            LateBuffers.flush();
        }
    }
}
