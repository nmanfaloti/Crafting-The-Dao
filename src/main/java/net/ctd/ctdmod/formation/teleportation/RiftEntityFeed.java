package net.ctd.ctdmod.formation.teleportation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.ctd.ctdmod.mixin.ChunkMapAccessor;
import net.ctd.ctdmod.mixin.TrackedEntityAccessor;
import net.ctd.ctdmod.network.RiftEntityPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.bundle.PacketAndPayloadAcceptor;

/**
 * Shows who is around a rift to the players in front of the other one. The game already makes messages about each
 * entity for the players nearby: this only listens to them and passes them on.
 */
final class RiftEntityFeed {
    /** Ticks between two choices of who is shown. */
    private static final int CHOICE_INTERVAL = 5;

    private final ServerLevel level;
    private final BlockPos center;
    private final BlockPos shownAt;
    private final int maxCreatures;
    private final AABB zone;
    private final Map<Entity, TrackedEntityAccessor> shown = new HashMap<>();
    /** One listener per viewer, as the game asks whose it is. */
    private final Map<ServerPlayer, Listener> viewers = new HashMap<>();
    private int age;

    /** Stands among the players who see an entity. */
    private record Listener(ServerPlayer player, List<Packet<?>> messages) implements ServerPlayerConnection {
        @Override
        public ServerPlayer getPlayer() {
            return player;
        }

        @Override
        public void send(Packet<?> message) {
            // Messages of mods are for the real entity, which the player may not have
            if (!(message instanceof ClientboundCustomPayloadPacket)) {
                messages.add(message);
            }
        }
    }

    /** @param shownAt centre of the rift through which they are seen */
    RiftEntityFeed(ServerLevel level, BlockPos center, BlockPos shownAt, int maxCreatures) {
        this.level = level;
        this.center = center;
        this.shownAt = shownAt;
        this.maxCreatures = maxCreatures;
        this.zone = AABB.of(RiftView.box(center));
    }

    void addViewer(ServerPlayer player) {
        Listener listener = new Listener(player, new ArrayList<>());
        viewers.put(player, listener);
        shown.forEach((entity, tracker) -> present(entity, tracker, listener));
    }

    void removeViewer(ServerPlayer player) {
        Listener listener = viewers.remove(player);
        if (listener != null) {
            shown.values().forEach(tracker -> tracker.ctdmod$listeners().remove(listener));
            // They will be shown again, as they are then, if the player comes back
            listener.messages.clear();
            listener.send(new ClientboundRemoveEntitiesPacket(
                    shown.keySet().stream().mapToInt(Entity::getId).toArray()));
            flush(listener);
        }
    }

    void tick() {
        if (viewers.isEmpty()) {
            return;
        }
        if (age++ % CHOICE_INTERVAL == 0) {
            choose();
        }
        for (Listener listener : viewers.values()) {
            flush(listener);
        }
    }

    private void flush(Listener listener) {
        if (!listener.messages.isEmpty() && !listener.player.hasDisconnected()) {
            PacketDistributor.sendToPlayer(listener.player,
                    new RiftEntityPayload(shownAt, List.copyOf(listener.messages)));
        }
        listener.messages.clear();
    }

    // CHOICE

    private void choose() {
        Set<Entity> chosen = findShown();
        Iterator<Map.Entry<Entity, TrackedEntityAccessor>> old = shown.entrySet().iterator();
        while (old.hasNext()) {
            Map.Entry<Entity, TrackedEntityAccessor> entry = old.next();
            Entity entity = entry.getKey();
            if (!chosen.contains(entity) || trackerOf(entity) != entry.getValue()) {
                entry.getValue().ctdmod$listeners().removeAll(viewers.values());
                viewers.values().forEach(
                        listener -> listener.send(new ClientboundRemoveEntitiesPacket(entity.getId())));
                old.remove();
            }
        }
        for (Entity entity : chosen) {
            TrackedEntityAccessor tracker = shown.containsKey(entity) ? null : trackerOf(entity);
            if (tracker != null) {
                shown.put(entity, tracker);
                viewers.values().forEach(listener -> present(entity, tracker, listener));
            }
        }
    }

    /** All the players of the zone, then the other entities closest to the rift. Riders come with their mount. */
    private Set<Entity> findShown() {
        Vec3 middle = Vec3.atBottomCenterOf(center);
        Set<Entity> chosen = new HashSet<>();
        int creatures = 0;
        for (Entity entity : level.getEntities((Entity) null, zone, entity -> !entity.isPassenger()).stream()
                .sorted(Comparator.comparing((Entity entity) -> !hasPlayer(entity))
                        .thenComparingDouble(entity -> entity.distanceToSqr(middle))).toList()) {
            List<Entity> group = entity.getSelfAndPassengers().filter(one -> !one.isSpectator()).toList();
            int added = (int) group.stream().filter(one -> !(one instanceof ServerPlayer)).count();
            if (creatures + added <= maxCreatures) {
                creatures += added;
                chosen.addAll(group);
            }
        }
        return chosen;
    }

    private static boolean hasPlayer(Entity entity) {
        return entity.getSelfAndPassengers().anyMatch(ServerPlayer.class::isInstance);
    }

    @Nullable
    private TrackedEntityAccessor trackerOf(Entity entity) {
        return entity.isRemoved() ? null : (TrackedEntityAccessor)
                ((ChunkMapAccessor) level.getChunkSource().chunkMap).ctdmod$trackers().get(entity.getId());
    }

    private static void present(Entity entity, TrackedEntityAccessor tracker, Listener listener) {
        if (entity.broadcastToPlayer(listener.player) || entity == listener.player) {
            tracker.ctdmod$messages().sendPairingData(listener.player,
                    new PacketAndPayloadAcceptor<ClientGamePacketListener>(listener::send));
            tracker.ctdmod$listeners().add(listener);
        }
    }

    void clear() {
        Collection<Listener> listeners = viewers.values();
        shown.values().forEach(tracker -> tracker.ctdmod$listeners().removeAll(listeners));
        shown.clear();
        viewers.clear();
    }
}
