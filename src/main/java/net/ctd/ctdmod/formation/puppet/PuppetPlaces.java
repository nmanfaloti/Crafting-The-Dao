package net.ctd.ctdmod.formation.puppet;

import java.util.Optional;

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
    /** How far from the centre they come out of the ground, in blocks. */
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
     * A free place near the centre of a formation.
     *
     * @param turn where to start looking around it, from 0 to 1
     */
    static Optional<Vec3> nearCore(ServerLevel level, BlockPos core, float turn, float size) {
        for (int distance = NEAREST; distance <= FARTHEST; distance++) {
            for (int i = 0; i < DIRECTIONS; i++) {
                float angle = (turn + (float) i / DIRECTIONS) * Mth.TWO_PI;
                BlockPos column = core.offset(Math.round(distance * Mth.cos(angle)), 0,
                        Math.round(distance * Mth.sin(angle)));
                for (int height : HEIGHTS) {
                    Vec3 place = Vec3.atBottomCenterOf(column.above(height));
                    if (isFree(level, place, size)) {
                        return Optional.of(place);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isFree(ServerLevel level, Vec3 place, float size) {
        AABB box = StonePuppet.boxAt(place, size);
        return level.isPositionEntityTicking(BlockPos.containing(place)) && SafePlace.isFree(level, box)
                && !level.noBlockCollision(null, box.expandTowards(0, -FLOOR, 0))
                && level.getEntitiesOfClass(StonePuppet.class, box).isEmpty();
    }

    /** Somewhere to walk to in a zone. */
    static Optional<Vec3> inside(ServerLevel level, FormationShape zone, float size, RandomSource random) {
        for (int i = 0; i < PATROL_TRIES; i++) {
            BlockPos pos = zone.randomPosition(random);
            while (pos.getY() >= zone.core().getY() && level.isLoaded(pos)
                    && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) {
                pos = pos.below();
            }
            Vec3 place = Vec3.atBottomCenterOf(pos);
            if (level.isLoaded(pos) && zone.contains(place)
                    && SafePlace.isFree(level, StonePuppet.boxAt(place, size))) {
                return Optional.of(place);
            }
        }
        return Optional.empty();
    }
}
