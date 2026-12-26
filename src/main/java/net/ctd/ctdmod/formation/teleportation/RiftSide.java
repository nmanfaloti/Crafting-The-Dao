package net.ctd.ctdmod.formation.teleportation;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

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

    private final ServerLevel level;
    private final BlockPos center;
    /** Known once the place is loaded. */
    @Nullable
    private RiftPlane plane;

    private RiftThreshold threshold;
    /** The players who know this rift. */
    private RiftAudience audience;

    /** Shows this side through the other one. */
    @Nullable
    private RiftWatch watch;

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
        threshold = new RiftThreshold(level, plane, 0, RiftPassage::isConcerned);
        audience = new RiftAudience(level, center, plane.base());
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
        return isLoaded(level, center);
    }

    static boolean isLoaded(ServerLevel level, BlockPos center) {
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

    void ignorePresent() {
        threshold.ignorePresent();
    }

    void addArrival(Entity entity) {
        threshold.addArrival(entity);
    }

    /** Those who touched the rift since the last call, with where they came from. */
    Map<Entity, Vec3> findEntering() {
        return threshold.findEntering();
    }

    // VIEW

    /**
     * Tells the players around about the rift, and shows the other side to the closest ones.
     *
     * @param maxCreatures how many creatures and objects of the other side are shown
     */
    void show(RiftSide other, int age, int maxCreatures) {
        Set<ServerPlayer> close = audience.update(
                player -> send(player, other, RiftPayload.Event.OPEN, age, Optional.empty()));
        close.removeIf(player -> Concealments.hides(player, other.level, AABB.of(RiftView.box(other.center))));
        if (other.watch == null) {
            other.watch = new RiftWatch(other.level, other.center, center, RiftView.box(other.center), maxCreatures);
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
        audience.forEach(player -> send(player, other, event, 0, Optional.empty()));
    }

    private void send(ServerPlayer player, RiftSide other, RiftPayload.Event event, int age,
            Optional<RiftView> shown) {
        PacketDistributor.sendToPlayer(player,
                new RiftPayload(event, RiftStyle.TORN, center, plane.facing(), other.plane.facing(), age, shown));
    }
}
