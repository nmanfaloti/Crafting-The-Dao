package net.ctd.ctdmod.client.remedy;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDRemedies;
import net.ctd.ctdmod.remedy.RemedyItem;
import net.minecraft.util.FastColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** How the remedies look: each in the colour of its herb. */
public final class RemedyClient {
    private RemedyClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(
                (stack, layer) -> layer == 1 ? FastColor.ARGB32.opaque(RemedyItem.remedy(stack).kind().color()) : -1,
                CTDRemedies.DRIED_HERB.get(), CTDRemedies.INFUSION.get(), CTDRemedies.POULTICE.get()));
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> {
            event.register(MortarRenderer.PESTLE);
            event.register(MortarRenderer.POWDER);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(CTDBlockEntities.DRYING_RACK.get(), DryingRackRenderer::new);
            event.registerBlockEntityRenderer(CTDBlockEntities.MORTAR.get(), MortarRenderer::new);
        });
    }
}
