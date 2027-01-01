package net.ctd.ctdmod.client.sect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.render.formation.rift.ShaderPacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The pieces of outfits that the graphics card keeps, gathered while the game draws the entities of the world, then drawn all together: getting ready to draw costs more than drawing.
 * Anything else, such as the inventory, a hologram or an outline, draws them by itself.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class OutfitQueue {
    private static final List<OutfitBuffer.Drawing> WAITING = new ArrayList<>();
    private static boolean isOpen;

    private OutfitQueue() {
    }

    /** Whether what is drawn to these buffers now can wait here. */
    static boolean takes(MultiBufferSource buffers) {
        return isOpen && buffers == Minecraft.getInstance().renderBuffers().bufferSource();
    }

    static void add(OutfitBuffer.Drawing drawing) {
        WAITING.add(drawing);
    }

    @SubscribeEvent
    static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            WAITING.clear();
            isOpen = OutfitBuffer.isReady() && !ShaderPacks.isInUse();
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES && isOpen) {
            isOpen = false;
            WAITING.sort(Comparator.comparing(OutfitBuffer.Drawing::texture));
            OutfitBuffer.draw(WAITING);
            WAITING.clear();
        }
    }
}
