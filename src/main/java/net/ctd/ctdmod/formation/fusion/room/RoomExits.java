package net.ctd.ctdmod.formation.fusion.room;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** The gates of the rooms where someone is, by number of the room. */
@EventBusSubscriber(modid = CTDMod.MODID)
final class RoomExits {
    private static final Map<Integer, RoomExit> EXITS = new HashMap<>();

    private RoomExits() {
    }

    private static RoomExit exitOf(ServerLevel level, SecretRoom room) {
        return EXITS.computeIfAbsent(room.number(), number -> new RoomExit(level, room));
    }

    /** Someone just came in. */
    static void addArrival(ServerLevel level, SecretRoom room, ServerPlayer player) {
        exitOf(level, room).addArrival(player);
    }

    @SubscribeEvent
    static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == SecretRoom.DIMENSION
                && !(level.players().isEmpty() && EXITS.isEmpty())) {
            tick(level);
        }
    }

    private static void tick(ServerLevel level) {
        SecretRooms rooms = SecretRooms.of(level.getServer());
        Map<Integer, List<ServerPlayer>> present = level.players().stream().filter(ServerPlayer::isAlive)
                .collect(Collectors.groupingBy(player -> SecretRoom.numberAt(player.position())));
        EXITS.keySet().retainAll(present.keySet());
        for (List<ServerPlayer> players : present.values()) {
            Optional<SecretRoom> room = rooms.at(players.getFirst().position());
            room.ifPresent(one -> exitOf(level, one).tick(players));
            for (ServerPlayer player : players) {
                boolean isLost = player.level() == level && !player.isCreative() && !player.isSpectator()
                        && room.filter(one -> one.holds(player.position())).isEmpty();
                if (isLost) {
                    WayOut.toSafety(player);
                }
            }
        }
    }

    static void onBlockChanged(ServerLevel level, BlockPos pos) {
        for (RoomExit exit : EXITS.values()) {
            exit.onBlockChanged(level, pos);
        }
    }

    static void clear() {
        EXITS.clear();
    }
}
