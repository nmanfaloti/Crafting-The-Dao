package net.ctd.ctdmod.client.village;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDMurim;
import net.ctd.ctdmod.village.murim.block.Swaying;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.common.NeoForge;

/** How the blocks of the murim villages move. */
public final class VillageClient {
    private VillageClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(CTDBlockEntities.SWAYING.get(), SwayingRenderer::new);
            event.registerBlockEntityRenderer(CTDBlockEntities.SLIDING_DOOR.get(), SlidingDoorRenderer::new);
            event.registerBlockEntityRenderer(CTDBlockEntities.SECT_BANNER.get(), SectBannerRenderer::new);
        });
        modEventBus.addListener(VillageClient::addModels);
        modEventBus.addListener(VillageClient::hideWhatSwings);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> Wind.tick());
    }

    /** The parts that move are not the whole of a block: the game does not load them by itself. */
    private static void addModels(ModelEvent.RegisterAdditional event) {
        CTDMurim.all().forEach(definition -> {
            if (definition.block() instanceof Swaying swaying) {
                definition.block().getStateDefinition().getPossibleStates().stream().filter(state -> swaying.swinging(state) != null).forEach(state -> {
                    event.register(SwayingRenderer.model(swaying.swinging(state)));
                    if (swaying.still(state) != null) {
                        event.register(SwayingRenderer.model(swaying.still(state)));
                    }
                });
            }
        });
        event.register(SectBannerRenderer.SMALL_MAST);
        event.register(SectBannerRenderer.GREAT_MAST);
    }

    private static void hideWhatSwings(ModelEvent.ModifyBakingResult event) {
        CTDMurim.all().forEach(definition -> {
            if (definition.block() instanceof Swaying swaying) {
                for (BlockState state : definition.block().getStateDefinition().getPossibleStates()) {
                    if (swaying.swinging(state) != null) {
                        event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state), (location, model) -> new StillModel(model));
                    }
                }
            }
        });
    }
}
