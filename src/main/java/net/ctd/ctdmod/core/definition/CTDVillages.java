package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.village.murim.BuildingPiece;
import net.ctd.ctdmod.village.murim.EarthPiece;
import net.ctd.ctdmod.village.murim.MurimVillageStructure;
import net.ctd.ctdmod.village.murim.StreetPiece;
import net.ctd.ctdmod.village.murim.event.EventTypes;
import net.ctd.ctdmod.village.murim.talk.reply.Replies;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The villages of the murim; where and how often they are found is told in {@code data/ctdmod/worldgen}. */
public final class CTDVillages {
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, CTDMod.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, CTDMod.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<MurimVillageStructure>> STRUCTURE = STRUCTURES.register("murim_village", () -> () -> MurimVillageStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> BUILDING = PIECES.register("village_building", () -> BuildingPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> STREET = PIECES.register("village_street", () -> StreetPiece::new);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> EARTH = PIECES.register("village_earth", () -> EarthPiece::new);

    private static final DeferredRegister<Activity> ACTIVITIES = DeferredRegister.create(Registries.ACTIVITY, CTDMod.MODID);
    /** What villagers do of their day, besides what the game knows: where they go then is told in {@code village_life}. */
    public static final DeferredHolder<Activity, Activity> OUTING = activity("outing");
    public static final DeferredHolder<Activity, Activity> EVENING = activity("evening");
    /** Children who do as the disciples do. */
    public static final DeferredHolder<Activity, Activity> MIMICRY = activity("mimicry");

    /** Those everybody knows are where they are expected. */
    public static final DeferredHolder<Activity, Activity> KEEPING = activity("keeping");

    private CTDVillages() {
    }

    private static DeferredHolder<Activity, Activity> activity(String name) {
        return ACTIVITIES.register(name, () -> new Activity(name));
    }

    public static void register(IEventBus modEventBus) {
        ACTIVITIES.register(modEventBus);
        Replies.register(modEventBus);
        EventTypes.register(modEventBus);
        STRUCTURES.register(modEventBus);
        PIECES.register(modEventBus);
    }
}
