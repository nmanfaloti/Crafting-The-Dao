package net.ctd.ctdmod.formation;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Shows a running formation: lights leave the flags and gather at the core. */
public final class FormationParticles {
    /** Height of the lights over the bottom of the blocks. */
    private static final double HEIGHT = 1.1;
    /** The particle loses 9% of its speed each tick, so this share of the way makes it stop at the core. */
    private static final double SPEED_PER_BLOCK = 0.09;

    private FormationParticles() {
    }

    public static void spawn(ServerLevel level, ActiveFormation formation) {
        FormationShape shape = formation.shape();
        List<ServerPlayer> viewers = level.getPlayers(
                player -> FormationSight.of(formation, player) == FormationSight.ALL
                        && !HiddenParts.areHiddenFrom(formation, player));
        Vec3 target = lightPosition(shape.core());
        for (BlockPos corner : shape.corners()) {
            Vec3 start = lightPosition(corner);
            Vec3 way = target.subtract(start);
            // With a count of 0, the three offsets are the direction of a single particle
            viewers.forEach(player -> level.sendParticles(player, ParticleTypes.END_ROD, false, start.x, start.y,
                    start.z, 0, way.x, way.y, way.z, SPEED_PER_BLOCK));
        }
    }

    private static Vec3 lightPosition(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0, HEIGHT, 0);
    }
}
