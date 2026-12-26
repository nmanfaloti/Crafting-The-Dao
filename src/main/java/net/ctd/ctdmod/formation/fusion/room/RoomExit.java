package net.ctd.ctdmod.formation.fusion.room;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.teleportation.RiftAudience;
import net.ctd.ctdmod.formation.teleportation.RiftCrossing;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.ctd.ctdmod.formation.teleportation.RiftStyle;
import net.ctd.ctdmod.formation.teleportation.RiftThreshold;
import net.ctd.ctdmod.formation.teleportation.RiftWatch;
import net.ctd.ctdmod.network.RiftPayload;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** The gate of a secret room, on the side of the room. Always open, whatever happened outside. */
final class RoomExit {
    private static final int LOOK_INTERVAL = SharedConstants.TICKS_PER_SECOND;
    /** The walls keep travellers a little away from the gate. */
    private static final double MARGIN = 0.1;
    /** How long the place outside may take to load, and its formations to merge again. */
    private static final int WAITING_TICKS = 15 * SharedConstants.TICKS_PER_SECOND;

    /**
     * What a player in the room was last told.
     *
     * @param portal where the gate leads for them, or empty if it closed: they only see a whirl
     * @param since  when they came, or last saw it open
     */
    private record Guest(Optional<GrainPortal> portal, long since) {
    }

    private final ServerLevel level;
    private final RiftPlane exit;
    private final RiftThreshold threshold;
    private final Map<ServerPlayer, Guest> guests = new HashMap<>();
    /** Shows the world around each gate where someone here came from. */
    private final Map<GrainPortal, RiftWatch> watches = new HashMap<>();

    RoomExit(ServerLevel level, SecretRoom room) {
        this.level = level;
        exit = room.exit();
        threshold = new RiftThreshold(level, exit, MARGIN, entity -> !RiftCrossing.playersOf(entity).isEmpty());
    }

    void addArrival(ServerPlayer player) {
        threshold.addArrival(player);
    }

    /** @param present the players in the room now */
    void tick(Collection<ServerPlayer> present) {
        guests.keySet().retainAll(present);
        boolean isLookTime = level.getGameTime() % LOOK_INTERVAL == 0;
        for (ServerPlayer player : present) {
            if (isLookTime || !guests.containsKey(player)) {
                look(player);
            }
        }
        showWorld();
        for (Map.Entry<Entity, Vec3> leaving : threshold.findEntering().entrySet()) {
            for (ServerPlayer player : List.copyOf(RiftCrossing.playersOf(leaving.getKey()))) {
                WayOut.take(player, leaving.getValue(), exit);
            }
        }
    }

    private void showWorld() {
        Map<GrainPortal, List<ServerPlayer>> viewers = guests.keySet().stream()
                .filter(player -> player.position().closerThan(exit.base(), RiftAudience.VIEW_DISTANCE))
                .filter(player -> guests.get(player).portal().filter(GrainPortal::isOpen).isPresent())
                .collect(Collectors.groupingBy(player -> guests.get(player).portal().orElseThrow()));
        watches.keySet().retainAll(viewers.keySet());
        viewers.forEach((portal, players) -> watches.computeIfAbsent(portal, open -> open.watchWorld(exit))
                .tick(players, (player, view) -> PacketDistributor.sendToPlayer(player,
                        portal.payloadInRoom(exit, RiftPayload.Event.VIEW, Optional.of(view)))));
    }

    void onBlockChanged(ServerLevel where, BlockPos pos) {
        watches.values().forEach(watch -> watch.onBlockChanged(where, pos));
    }

    /** Tells a player where the gate leads, if it changed, and keeps the place outside loaded. */
    private void look(ServerPlayer player) {
        Optional<RoomVisit> visit = player.getExistingData(CTDAttachments.ROOM_VISIT);
        Optional<GrainPortal> portal = visit.flatMap(GrainPortals::of);
        Guest before = guests.get(player);
        long now = level.getGameTime();
        long since = before == null || portal.isPresent() ? now : before.since();
        guests.put(player, new Guest(portal, since));
        if (before == null || !before.portal().equals(portal)) {
            PacketDistributor.sendToPlayer(player, portal
                    .map(open -> open.payloadInRoom(exit, RiftPayload.Event.OPEN, Optional.empty()))
                    .orElseGet(this::closedGate));
        }
        if (now - since < WAITING_TICKS) {
            visit.ifPresent(this::keepOutside);
        }
    }

    private void keepOutside(RoomVisit visit) {
        ServerLevel outside = level.getServer().getLevel(visit.core().dimension());
        if (outside != null) {
            RoomTickets.keepOutside(outside, visit.core().pos());
        }
    }

    private RiftPayload closedGate() {
        return new RiftPayload(RiftPayload.Event.OPEN, RiftStyle.GATE_MIRRORED, exit.center(), exit.facing(),
                exit.facing(), LOOK_INTERVAL, Optional.empty());
    }
}
