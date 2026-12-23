package net.ctd.ctdmod.formation.teleportation;

import java.util.Optional;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Finds where a traveller can stand when leaving a rift: never in a block, in lava or over a hole. */
final class RiftArrival {
    /** The block of the centre takes this much room on each side of the rift. */
    private static final double CENTER_ROOM = 0.55;
    private static final double[] EXTRA_DISTANCES = {0, 1};
    /** The floor may be this much lower than the feet. */
    private static final double MAX_DROP = 3;

    private RiftArrival() {
    }

    /**
     * @param side  1 to leave from the front of the rift, -1 from the back. The other side is only used if this one is
     *              blocked
     * @param aside where the traveller entered, from the middle of the rift
     * @param up    how high they entered
     */
    static Optional<Vec3> find(ServerLevel level, RiftPlane rift, EntityDimensions size, int side, double aside,
            double up) {
        double distance = CENTER_ROOM + size.width() / 2;
        double[] places = {aside, 0, 1, -1};
        double[] heights = {Math.max(up, 0), 0, 1, -1, 2};
        for (int way : new int[] {side, -side}) {
            for (double extra : EXTRA_DISTANCES) {
                for (double height : heights) {
                    for (double place : places) {
                        Vec3 spot = rift.at(way * (distance + extra), place, height);
                        if (isFree(level, size.makeBoundingBox(spot))) {
                            return Optional.of(spot);
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isFree(ServerLevel level, AABB box) {
        return level.noCollision(box) && !level.noBlockCollision(null, box.expandTowards(0, -MAX_DROP, 0))
                && level.getBlockStatesIfLoaded(box.expandTowards(0, -MAX_DROP, 0))
                        .noneMatch(state -> state.getFluidState().is(FluidTags.LAVA));
    }
}
