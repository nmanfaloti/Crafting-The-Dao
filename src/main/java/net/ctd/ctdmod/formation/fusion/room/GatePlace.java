package net.ctd.ctdmod.formation.fusion.room;

import java.util.Optional;

import net.ctd.ctdmod.formation.fusion.MergedZones;
import net.ctd.ctdmod.formation.teleportation.RiftArrival;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Finds where the gate of a secret room can stand, behind the seal of two merged formations. */
final class GatePlace {
    /** From the seal, the best first: the ground may not be flat, and both centres may not be at the same height. */
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2, 3, -3, 4, -4};
    private static final double DEPTH = 0.8;
    /** Blocks may touch the edges of the gate, which is round. */
    private static final double MARGIN = 0.3;

    private GatePlace() {
    }

    /** Across the way from one centre to the other if it can. */
    static Optional<RiftPlane> find(ServerLevel level, MergedZones zones) {
        Vec3 way = MergedZones.centerOf(zones.second()).subtract(MergedZones.centerOf(zones.first()));
        Direction along = Direction.getNearest(way.x, 0, way.z);
        BlockPos seal = BlockPos.containing(zones.middle().add(0, 0.01, 0));
        for (Direction facing : new Direction[] {along.getClockWise(), along.getCounterClockWise(), along,
                along.getOpposite()}) {
            for (int height : HEIGHTS) {
                RiftPlane gate = new RiftPlane(seal.above(height), facing);
                if (isFree(level, gate)) {
                    return Optional.of(gate);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isFree(ServerLevel level, RiftPlane gate) {
        double side = RiftPlane.WIDTH / 2 - MARGIN;
        AABB space = new AABB(gate.at(-DEPTH, -side, MARGIN), gate.at(DEPTH, side, RiftPlane.HEIGHT - 2 * MARGIN));
        return level.noBlockCollision(null, space)
                && RiftArrival.find(level, gate, EntityType.PLAYER.getDimensions(), 1, 0, 0)
                        .filter(spot -> Math.abs(spot.y - gate.base().y) < 1).isPresent();
    }
}
