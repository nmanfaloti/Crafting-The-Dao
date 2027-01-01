package net.ctd.ctdmod.client.village;

import java.util.stream.Stream;
import net.ctd.ctdmod.core.definition.BlockDefinition;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDFurniture;
import net.ctd.ctdmod.core.definition.CTDMurim;
import net.ctd.ctdmod.village.murim.block.Swaying;
import net.ctd.ctdmod.village.murim.furniture.FurnitureBlock;
import net.ctd.ctdmod.village.murim.furniture.Role;
import net.ctd.ctdmod.village.murim.furniture.Storing;
import net.ctd.ctdmod.village.murim.furniture.Struck;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.entity.NoopRenderer;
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
            event.registerBlockEntityRenderer(CTDBlockEntities.STRUCK.get(), StruckRenderer::new);
            event.registerBlockEntityRenderer(CTDBlockEntities.STORAGE.get(), StorageRenderer::new);
            event.registerEntityRenderer(CTDEntities.SEAT.get(), NoopRenderer::new);
        });
        modEventBus.addListener(VillageClient::addModels);
        modEventBus.addListener(VillageClient::hideWhatSwings);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> Wind.tick());
        LowBeds.register(NeoForge.EVENT_BUS);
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
        having(Storing.class).forEach(furniture -> {
            event.register(StorageRenderer.body(furniture));
            ((Storing) furniture.role()).leaves().forEach(leaf -> event.register(StorageRenderer.leaf(furniture, leaf)));
        });
        having(Struck.class).forEach(furniture -> {
            event.register(StruckRenderer.moving(furniture));
            if (furniture.role() instanceof Struck struck && struck.framed()) {
                event.register(StruckRenderer.still(furniture));
            }
        });
        event.register(SectBannerRenderer.SMALL_MAST);
        event.register(SectBannerRenderer.GREAT_MAST);
    }

    private static Stream<FurnitureBlock> having(Class<? extends Role> role) {
        return CTDFurniture.all().stream().map(BlockDefinition::block).filter(FurnitureBlock.class::isInstance).map(FurnitureBlock.class::cast)
                .filter(furniture -> role.isInstance(furniture.role()));
    }

    private static void hide(ModelEvent.ModifyBakingResult event, BlockState state) {
        event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state), (location, model) -> new StillModel(model));
    }

    private static void hideWhatSwings(ModelEvent.ModifyBakingResult event) {
        Stream.of(Struck.class, Storing.class).flatMap(VillageClient::having).forEach(furniture -> furniture.getStateDefinition().getPossibleStates().forEach(state -> hide(event, state)));
        CTDMurim.all().forEach(definition -> {
            if (definition.block() instanceof Swaying swaying) {
                for (BlockState state : definition.block().getStateDefinition().getPossibleStates()) {
                    if (swaying.swinging(state) != null) {
                        hide(event, state);
                    }
                }
            }
        });
    }
}
