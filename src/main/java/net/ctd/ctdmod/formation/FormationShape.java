package net.ctd.ctdmod.formation;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The square of a formation: a core in the centre and a flag at each corner, at the same height.
 *
 * @param radius distance from the core to the flags along each axis, in blocks
 */
public record FormationShape(BlockPos core, int radius) {
    /** The zone starts this many blocks under the core. */
    private static final int BLOCKS_BELOW = 1;
    /** The zone goes up to this many blocks over the core. */
    private static final int BLOCKS_ABOVE = 4;

    /** The largest square of flags around the core, up to {@code maxRadius}. */
    public static Optional<FormationShape> find(Level level, BlockPos core, int maxRadius) {
        for (int radius = maxRadius; radius > 0; radius--) {
            FormationShape shape = new FormationShape(core, radius);
            if (shape.corners().stream().allMatch(corner -> level.isLoaded(corner) && isFlag(level, corner))) {
                return Optional.of(shape);
            }
        }
        return Optional.empty();
    }

    /** Whether no flag is missing. A flag in an unloaded chunk is not missing. */
    public boolean isIntact(Level level) {
        return corners().stream().allMatch(corner -> !level.isLoaded(corner) || isFlag(level, corner));
    }

    public List<BlockPos> corners() {
        return List.of(
                core.offset(-radius, 0, -radius),
                core.offset(-radius, 0, radius),
                core.offset(radius, 0, -radius),
                core.offset(radius, 0, radius));
    }

    public boolean contains(Vec3 position) {
        return horizontalDistance(position) <= radius + 0.5
                && position.y >= core.getY() - BLOCKS_BELOW
                && position.y < core.getY() + BLOCKS_ABOVE + 1;
    }

    /** How far a position is from the core: 0 in the centre, 1 at the edge. */
    public double distanceRatio(Vec3 position) {
        return Math.min(1, horizontalDistance(position) / radius);
    }

    /** Length of a side of the zone, in blocks. */
    public int side() {
        return radius * 2 + 1;
    }

    private double horizontalDistance(Vec3 position) {
        Vec3 center = core.getCenter();
        return Math.max(Math.abs(position.x - center.x), Math.abs(position.z - center.z));
    }

    private static boolean isFlag(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(CTDBlocks.FORMATION_FLAG.block());
    }
}
