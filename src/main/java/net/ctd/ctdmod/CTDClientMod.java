package net.ctd.ctdmod;

import net.ctd.ctdmod.client.render.AlchemyCauldronRenderer;
import net.ctd.ctdmod.client.animation.CraftingAnimations;
import net.ctd.ctdmod.client.minigame.MiniGameKeys;
import net.ctd.ctdmod.client.minigame.MiniGameScreens;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only mod initializer. Loaded only on the physical client; safe to use client-side APIs.
 *
 * Registers the config screen and client lifecycle handlers via {@link EventBusSubscriber}.
 */
@Mod(value = CTDMod.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class CTDClientMod {
    public CTDClientMod(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    /**
     * Runs when the client is set up. Use for client-only initialization.
     *
     * @param event the client setup event
     */
    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        CTDMod.LOGGER.info("CTD Mod client setup");
        event.enqueueWork(() -> {
            CraftingAnimations.registerDefaults();
            MiniGameScreens.registerDefaults();
        });
    }

    @SubscribeEvent
    static void registerKeys(RegisterKeyMappingsEvent event) {
        MiniGameKeys.register(event);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CTDBlockEntities.ALCHEMY_CAULDRON.get(), AlchemyCauldronRenderer::new);
    }
}
