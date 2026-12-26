package net.ctd.ctdmod.formation.puppet;

import java.util.Optional;
import java.util.function.Predicate;

import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.SafePlace;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Where puppets can stand. */
final class PuppetPlaces {
    /** How far from a centre they stand, in blocks. */
    private static final int NEAREST = 2;
    private static final int FARTHEST = 5;
    private static final int DIRECTIONS = 16;
    /** Heights tried around the one of the centre, the best first. */
    private static final int[] HEIGHTS = {0, 1, -1, 2};
    private static final int PATROL_TRIES = 6;
    private static final double FLOOR = 0.1;

    private PuppetPlaces() {
    }

    /**
     * A free place near the centre of a formation, or near what they guard.
     *
     * @param turn where to start looking around it, from 0 to 1
     * @param ignored those that will not be in the way
     */
    static Optional<Vec3> around(ServerLevel level, BlockPos center, float turn, float size,
            Predicate<StonePuppet> ignored) {
        for (int distance = NEAREST; distance <= FARTHEST; distance++) {
            for (int i = 0; i < DIRECTIONS; i++) {
                float angle = (turn + (float) i / DIRECTIONS) * Mth.TWO_PI;
                BlockPos column = center.offset(Math.round(distance * Mth.cos(angle)), 0,
                        Math.round(distance * Mth.sin(angle)));
                for (int height : HEIGHTS) {
                    Vec3 place = Vec3.atBottomCenterOf(column.above(height));
                    if (isFree(level, place, size, ignored)) {
                        return Optional.of(place);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isFree(ServerLevel level, Vec3 place, float size, Predicate<StonePuppet> ignored) {
        BlockPos feet = BlockPos.containing(place);
        if (!level.isPositionEntityTicking(feet) || level.getBlockState(feet).isCollisionShapeFullBlock(level, feet)) {
            return false;
        }
        AABB box = StonePuppet.boxAt(place, size);
        AABB floor = new AABB(box.minX, box.minY - FLOOR, box.minZ, box.maxX, box.minY, box.maxZ);
        return !level.noBlockCollision(null, floor) && SafePlace.isFree(level, box) // The quickest to know first
                && level.getEntitiesOfClass(StonePuppet.class, box, ignored.negate()).isEmpty();
    }

    /** Where one would fall from a place of a zone. */
    static BlockPos floorUnder(ServerLevel level, BlockPos pos, FormationShape zone) {
        BlockPos floor = pos;
        while (floor.getY() >= zone.core().getY() && level.isLoaded(floor)
                && level.getBlockState(floor.below()).getCollisionShape(level, floor.below()).isEmpty()) {
            floor = floor.below();
        }
        return floor;
    }

    /** Somewhere to walk to in a zone. */
    static Optional<Vec3> inside(ServerLevel level, FormationShape zone, float size, RandomSource random) {
        for (int i = 0; i < PATROL_TRIES; i++) {
            BlockPos pos = floorUnder(level, zone.randomPosition(random), zone);
            Vec3 place = Vec3.atBottomCenterOf(pos);
            if (level.isLoaded(pos) && zone.contains(place)
                    && SafePlace.isFree(level, StonePuppet.boxAt(place, size))) {
                return Optional.of(place);
            }
        }
        return Optional.empty();
    }
}
