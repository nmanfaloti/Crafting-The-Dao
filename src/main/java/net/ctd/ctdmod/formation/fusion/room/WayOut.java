package net.ctd.ctdmod.formation.fusion.room;

import java.util.Optional;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.SafePlace;
import net.ctd.ctdmod.formation.teleportation.RiftCrossing;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Takes someone out of a secret room. There is always a way: the gate, a safe place close to it, or their bed. */
final class WayOut {
    /** How far from the gate a safe place is looked for, in blocks. */
    private static final int RADIUS = 10;
    /** The same up and down, the closest first. */
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5, 6, -6};

    private WayOut() {
    }

    /** @param exit the gate they touch, coming from {@code previous} */
    static void take(ServerPlayer player, Vec3 previous, RiftPlane exit) {
        player.stopRiding();
        Optional<GrainPortal> portal = player.getExistingData(CTDAttachments.ROOM_VISIT).flatMap(GrainPortals::of);
        boolean hasLeft = portal.flatMap(open -> RiftCrossing.move(player, player.position(), previous, exit,
                open.level(), open.gate().turned())).isPresent();
        if (!hasLeft) {
            toSafety(player);
        }
        portal.filter(open -> player.level() == open.level()).ifPresent(open -> open.welcome(player));
    }

    /** Where they came from, or else where they would live again. */
    static void toSafety(ServerPlayer player) {
        player.stopRiding();
        player.changeDimension(player.getExistingData(CTDAttachments.ROOM_VISIT)
                .flatMap(visit -> closeTo(player, visit))
                .orElseGet(() -> player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING)));
        player.resetFallDistance();
    }

    private static Optional<DimensionTransition> closeTo(ServerPlayer player, RoomVisit visit) {
        ServerLevel level = player.server.getLevel(visit.core().dimension());
        if (level == null) {
            return Optional.empty();
        }
        BlockPos middle = BlockPos.containing(visit.gate().at(1, 0, 0));
        ChunkPos.rangeClosed(new ChunkPos(middle.offset(-RADIUS, 0, -RADIUS)),
                new ChunkPos(middle.offset(RADIUS, 0, RADIUS))).forEach(chunk -> level.getChunk(chunk.x, chunk.z));
        for (int radius = 0; radius <= RADIUS; radius++) {
            for (int height : HEIGHTS) {
                for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-radius, height, -radius),
                        middle.offset(radius, height, radius))) {
                    boolean isOnEdge = Math.max(Math.abs(pos.getX() - middle.getX()),
                            Math.abs(pos.getZ() - middle.getZ())) == radius;
                    Vec3 spot = pos.getBottomCenter();
                    if (isOnEdge && SafePlace.isFree(level,
                            player.getDimensions(player.getPose()).makeBoundingBox(spot))) {
                        return Optional.of(new DimensionTransition(level, spot, Vec3.ZERO,
                                visit.gate().facing().toYRot(), 0, DimensionTransition.DO_NOTHING));
                    }
                }
            }
        }
        return Optional.empty();
    }
}
