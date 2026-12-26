package net.ctd.ctdmod.formation.fusion.room;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** The gates of secret rooms that are in the world now, in all dimensions. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class GrainPortals {
    private static final List<GrainPortal> OPEN = new ArrayList<>();

    private GrainPortals() {
    }

    static void add(GrainPortal portal) {
        OPEN.add(portal);
    }

    static void remove(GrainPortal portal) {
        OPEN.remove(portal);
    }

    /** The gate a player took, if it is still there. */
    static Optional<GrainPortal> of(RoomVisit visit) {
        return OPEN.stream().filter(portal -> portal.isGateOf(visit)).findFirst();
    }

    /** Called for each block that changes in the game: must be quick. */
    public static void onBlockChanged(ServerLevel level, BlockPos pos) {
        for (GrainPortal portal : OPEN) {
            portal.onBlockChanged(level, pos);
        }
        RoomExits.onBlockChanged(level, pos);
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        OPEN.clear();
        RoomExits.clear();
    }
}
