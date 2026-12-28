package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.worldgen.landmark.AwayFromBuildings;
import net.ctd.ctdmod.worldgen.landmark.BridgePiece;
import net.ctd.ctdmod.worldgen.landmark.LandmarkPiece;
import net.ctd.ctdmod.worldgen.landmark.LandmarkStructure;
import net.ctd.ctdmod.worldgen.landmark.StairwayPiece;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What is built in the lands of cultivation; which building, where and how often is told in {@code data/ctdmod/worldgen}. */
public final class CTDLandmarks {
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, CTDMod.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, CTDMod.MODID);
    private static final DeferredRegister<PlacementModifierType<?>> PLACEMENTS = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, CTDMod.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<LandmarkStructure>> STRUCTURE = STRUCTURES.register("landmark", () -> () -> LandmarkStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> BUILDING = PIECES.register("landmark_building",
            () -> (StructurePieceType.StructureTemplateType) LandmarkPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> BRIDGE = PIECES.register("landmark_bridge", () -> (StructurePieceType.ContextlessType) BridgePiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> STAIRWAY = PIECES.register("landmark_stairway", () -> (StructurePieceType.ContextlessType) StairwayPiece::new);
    public static final DeferredHolder<PlacementModifierType<?>, PlacementModifierType<AwayFromBuildings>> AWAY_FROM_BUILDINGS =
            PLACEMENTS.register("away_from_buildings", () -> () -> AwayFromBuildings.CODEC);

    private CTDLandmarks() {
    }

    public static void register(IEventBus modEventBus) {
        STRUCTURES.register(modEventBus);
        PIECES.register(modEventBus);
        PLACEMENTS.register(modEventBus);
    }
}
