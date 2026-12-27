package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.vfx.Hologram;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.minecraft.client.Minecraft;

/** Does not draw those whose technique hides them, nor their own hands before their eyes. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class Unseen {
    private Unseen() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onBody(RenderLivingEvent.Pre<?, ?> event) {
        if (BoonLights.hides(event.getEntity()) && !Hologram.isDrawing()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onHand(RenderHandEvent event) {
        if (Minecraft.getInstance().player != null && BoonLights.hides(Minecraft.getInstance().player)) {
            event.setCanceled(true);
        }
    }
}
