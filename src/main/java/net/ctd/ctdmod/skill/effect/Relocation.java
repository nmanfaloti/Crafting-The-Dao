package net.ctd.ctdmod.skill.effect;

import java.util.stream.Stream;

import net.ctd.ctdmod.cultivation.flight.ArtifactFlight;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.trap.Confinement;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Whether a skill may put someone at another place at once. On the server. */
final class Relocation {
    private Relocation() {
    }

    /** Whether the place is large enough, and no formation keeps them from going there. There may be a hole below. */
    static boolean isAllowed(LivingEntity body, Vec3 to) {
        return fits(body, to) && !isBarred(body, to);
    }

    /** Whether they would be in the world, and in no block. */
    static boolean fits(LivingEntity body, Vec3 to) {
        Level level = body.level();
        AABB box = body.getBoundingBox().move(to.subtract(body.position()));
        return to.y >= level.getMinBuildHeight() && level.getWorldBorder().isWithinBounds(box) && level.noBlockCollision(body, box);
    }

    /** Whether a formation holds them, or stops them on the way in or out. */
    static boolean isBarred(LivingEntity body, Vec3 to) {
        Vec3 from = body.position();
        return Confinement.around(body).isPresent()
                || Stream.of(from, to).flatMap(place -> FormationManager.at(body.level(), place).stream())
                        .anyMatch(formation -> bars(formation, body, from, to));
    }

    /** Puts someone there, still. Their eyes stay free. */
    static void put(LivingEntity body, Vec3 to) {
        body.setDeltaMovement(Vec3.ZERO);
        body.resetFallDistance();
        if (body instanceof ServerPlayer player) {
            player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot(), RelativeMovement.ROTATION);
            ArtifactFlight.carry(player);
        } else {
            body.teleportTo(to.x, to.y, to.z);
        }
        body.hurtMarked = true;
    }

    private static boolean bars(ActiveFormation formation, LivingEntity body, Vec3 from, Vec3 to) {
        return formation.shape().contains(from) != formation.shape().contains(to) && formation.formation().effect().bars(formation, body);
    }
}
