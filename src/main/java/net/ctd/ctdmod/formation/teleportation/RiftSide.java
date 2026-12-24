package net.ctd.ctdmod.formation.teleportation;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.concealment.Concealments;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.TeleportationEffect;
import net.ctd.ctdmod.network.RiftPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** One of the two ends of a {@link SpatialRift}: keeps its place loaded, watches who comes and shows it to players. */
final class RiftSide {
    private static final TicketType<BlockPos> TICKET = TicketType.create(CTDMod.MODID + ":rift", Vec3i::compareTo);
    /** How many chunks around the one of the rift hold the whole {@link RiftView}. */
    private static final int VIEW_CHUNKS = Mth.positiveCeilDiv(RiftView.RADIUS, SectionPos.SECTION_SIZE);
    /** Makes all of them tick: the game only loads the last two rings of a ticket. */
    private static final int TICKET_DISTANCE = VIEW_CHUNKS + 2;

    /** Players closer than this know that the rift is open. */
    private static final double SEEN_DISTANCE = 96;
    /** Players closer than this get the view, a little before they can see it. */
    private static final double VIEW_DISTANCE = 24;
    /** Someone may be this far and still touch the rift in the next tick. */
    private static final double WATCHED_DISTANCE = 4;
    /** Closer than this to the centre block is touching it. */
    private static final double CONTACT = 0.05;
    /** Who just arrived must go this far from the rift before taking it again. */
    private static final double LEAVING_DISTANCE = 0.8;

    private final ServerLevel level;
    private final BlockPos center;
    /** Known once the place is loaded. */
    @Nullable
    private RiftPlane plane;

    private Map<UUID, Vec3> lastPositions = new HashMap<>();
    private final Set<UUID> arrivals = new HashSet<>();

    /** Shows this side through the other one. */
    @Nullable
    private RiftWatch watch;
    /** The players who know this rift. */
    private final Set<ServerPlayer> watchers = new HashSet<>();

    RiftSide(ServerLevel level, BlockPos center) {
        this.level = level;
        this.center = center;
    }

    ServerLevel level() {
        return level;
    }

    boolean isAt(GlobalPos place) {
        return level.dimension().equals(place.dimension()) && center.equals(place.pos());
    }

    RiftPlane plane() {
        return plane;
    }

    void place(SpatialLink link) {
        plane = new RiftPlane(center, link.facing());
    }

    // LOADING

    void keepLoaded() {
        level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(center), TICKET_DISTANCE, center);
    }

    void release() {
        if (watch != null) {
            watch.clear();
        }
        level.getChunkSource().removeRegionTicket(TICKET, new ChunkPos(center), TICKET_DISTANCE, center);
    }

    /** Whether the whole place is loaded. Also keeps a dimension without players running. */
    boolean isLoaded() {
        level.resetEmptyTime();
        int chunkX = SectionPos.blockToSectionCoord(center.getX());
        int chunkZ = SectionPos.blockToSectionCoord(center.getZ());
        for (int x = -VIEW_CHUNKS; x <= VIEW_CHUNKS; x++) {
            for (int z = -VIEW_CHUNKS; z <= VIEW_CHUNKS; z++) {
                if (level.getChunkSource().getChunkNow(chunkX + x, chunkZ + z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The Teleportation formation of this side, running or not. Only call it once loaded. */
    Optional<FormationRunner> formation() {
        return FormationCenter.runnerAt(level, center)
                .filter(formation -> formation.effect() instanceof TeleportationEffect);
    }

    // TRAVELLERS

    /** Those standing in the rift when it opens do not go through it. */
    void ignorePresent() {
        for (Entity entity : nearby()) {
            if (isTouched(entity, entity.position())) {
                arrivals.add(entity.getUUID());
            }
        }
    }

    void addArrival(Entity entity) {
        arrivals.add(entity.getUUID());
    }

    /** Those who touched the rift since the last call, with where they came from. */
    Map<Entity, Vec3> findEntering() {
        Map<UUID, Vec3> positions = new HashMap<>();
        Map<Entity, Vec3> entering = new HashMap<>();
        for (Entity entity : nearby()) {
            UUID id = entity.getUUID();
            Vec3 position = entity.position();
            Vec3 previous = lastPositions.getOrDefault(id, position);
            positions.put(id, position);
            if (arrivals.contains(id)) {
                if (hasLeft(entity)) {
                    arrivals.remove(id);
                }
            } else if (isTouched(entity, previous)) {
                entering.put(entity, previous);
            }
        }
        lastPositions = positions;
        arrivals.retainAll(positions.keySet());
        return entering;
    }

    /** A core stands in the middle of its rift: nobody can walk through it, so touching it is enough. */
    private boolean isTouched(Entity entity, Vec3 previous) {
        return plane.isTouched(previous, entity.position(), entity.getBbWidth())
                || level.getBlockState(center).getCollisionShape(level, center).toAabbs().stream()
                        .anyMatch(box -> box.move(center).inflate(CONTACT).intersects(entity.getBoundingBox()));
    }

    private boolean hasLeft(Entity entity) {
        return Math.abs(plane.ahead(entity.position())) > LEAVING_DISTANCE + entity.getBbWidth() / 2
                || Math.abs(plane.aside(entity.position())) > RiftPlane.WIDTH / 2 + LEAVING_DISTANCE;
    }

    /** Everything near the rift that could go through by itself: a mount counts with its riders. */
    private List<Entity> nearby() {
        return level.getEntities((Entity) null, plane.around(WATCHED_DISTANCE),
                entity -> entity.isAlive() && !entity.isPassenger() && RiftPassage.isConcerned(entity));
    }

    // VIEW

    /**
     * Tells the players around about the rift, and shows the other side to the closest ones.
     *
     * @param maxCreatures how many creatures and objects of the other side are shown
     */
    void show(RiftSide other, int age, int maxCreatures) {
        watchers.removeIf(player -> player.hasDisconnected() || player.level() != level);
        Set<ServerPlayer> close = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            double distance = Math.sqrt(player.distanceToSqr(plane.base()));
            if (distance > SEEN_DISTANCE || Concealments.hides(player, center)) {
                continue;
            }
            if (watchers.add(player)) {
                send(player, other, RiftPayload.Event.OPEN, age, Optional.empty());
            }
            if (distance <= VIEW_DISTANCE
                    && !Concealments.hides(player, other.level, AABB.of(RiftView.box(other.center)))) {
                close.add(player);
            }
        }
        if (other.watch == null) {
            other.watch = new RiftWatch(other.level, other.center, center, maxCreatures);
        }
        other.watch.tick(close,
                (player, view) -> send(player, other, RiftPayload.Event.VIEW, age, Optional.of(view)));
    }

    void onBlockChanged(ServerLevel where, BlockPos pos) {
        if (watch != null) {
            watch.onBlockChanged(where, pos);
        }
    }

    /** Tells the players who know the rift that something happened to it. */
    void announce(RiftSide other, RiftPayload.Event event) {
        for (ServerPlayer player : watchers) {
            if (!player.hasDisconnected() && player.level() == level) {
                send(player, other, event, 0, Optional.empty());
            }
        }
    }

    private void send(ServerPlayer player, RiftSide other, RiftPayload.Event event, int age,
            Optional<RiftView> shown) {
        PacketDistributor.sendToPlayer(player,
                new RiftPayload(event, center, plane.facing(), other.plane.facing(), age, shown));
    }
}
