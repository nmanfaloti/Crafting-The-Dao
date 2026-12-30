package net.ctd.ctdmod.skill.effect;

import java.util.Optional;
import java.util.function.Predicate;

import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.SafePlace;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Where what is in a sleeve can come out. */
final class SleeveExit {
    /** Blocks between two places that are tried on the way. */
    private static final double STEP = 0.5;
    /** How far below the look the ground is looked for, in blocks. */
    private static final double DROP = 4;
    /** How far around a place is looked for when it has to come out, in blocks. */
    private static final int AROUND = 4;
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2, 3, -3};

    private SleeveExit() {
    }

    /** The farthest place on the way someone looks where a body can stand, or nothing. @param distance in blocks */
    static Optional<Vec3> ahead(ServerPlayer caster, LivingEntity body, double distance) {
        Vec3 eyes = caster.getEyePosition();
        Vec3 way = caster.getLookAngle();
        for (double far = distance; far >= STEP; far -= STEP) {
            Vec3 there = eyes.add(way.scale(far));
            if (clip(caster, eyes, there).getType() != HitResult.Type.MISS) {
                continue;
            }
            Vec3 floor = clip(caster, there, there.subtract(0, DROP, 0)).getLocation();
            if (Relocation.isAllowed(body, floor)) {
                return Optional.of(floor);
            }
        }
        return Optional.empty();
    }

    private static BlockHitResult clip(ServerPlayer caster, Vec3 from, Vec3 to) {
        return caster.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
    }

    /** Whether this is in the zone of a formation that belongs to someone else. */
    static boolean isForeign(ServerPlayer caster, Vec3 place) {
        return FormationManager.at(caster.level(), place).stream().anyMatch(formation -> formation.owner() != null && !formation.owner().equals(caster.getUUID()));
    }

    /**
     * The nearest place around another where a body can stand, or that one itself. Nothing if there is none: whoever asks then keeps the
     * body where it is.
     *
     * @param allowed what else the place must be
     */
    static Optional<Vec3> near(ServerLevel level, Vec3 middle, LivingEntity body, Predicate<Vec3> allowed) {
        BlockPos start = BlockPos.containing(middle);
        for (int radius = 1; radius <= AROUND; radius++) {
            for (int height : HEIGHTS) {
                for (BlockPos pos : BlockPos.betweenClosed(start.offset(-radius, height, -radius), start.offset(radius, height, radius))) {
                    boolean isOnEdge = Math.max(Math.abs(pos.getX() - start.getX()), Math.abs(pos.getZ() - start.getZ())) == radius;
                    if (isOnEdge && level.isLoaded(pos)) {
                        Vec3 place = pos.getBottomCenter();
                        if (Relocation.fits(body, place) && SafePlace.isFree(level, body.getDimensions(body.getPose()).makeBoundingBox(place)) && allowed.test(place)) {
                            return Optional.of(place);
                        }
                    }
                }
            }
        }
        return Optional.of(middle).filter(place -> Relocation.fits(body, place) && allowed.test(place));
    }
}
