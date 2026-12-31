package net.ctd.ctdmod.combat;

import java.util.Set;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Puts someone who had vanished back somewhere, if there is room for them. On the server only. */
public final class Reappear {
    /** How far under their feet there must be a ground, and between two places that are tried, in blocks. */
    private static final double DEEP = 3;
    private static final double STEP = 1;
    private static final double EASE = 0.05;

    private Reappear() {
    }

    /** @param way where they look then, level. Tells whether they could */
    public static boolean at(LivingEntity body, Vec3 place, Vec3 way) {
        if (!hasRoom(body, place)) {
            return false;
        }
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        body.teleportTo((ServerLevel) body.level(), place.x, place.y, place.z, Set.of(), yaw, 0);
        if (body instanceof Mob) {
            body.setYBodyRot(yaw);
            body.setYHeadRot(yaw);
        }
        return true;
    }

    /** As near to a place as they can, on the way there from another, and never past a {@link SealedWay sealed} wall. */
    public static boolean near(LivingEntity body, Vec3 place, Vec3 from, Vec3 way) {
        place = SealedWay.before(body.level(), from, place);
        Vec3 back = from.subtract(place);
        double far = back.length();
        for (double gone = 0; gone < far; gone += STEP) {
            if (at(body, place.add(back.scale(gone / far)), way)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasRoom(LivingEntity body, Vec3 place) {
        AABB box = body.getDimensions(body.getPose()).makeBoundingBox(place).deflate(EASE);
        return body.level().noCollision(body, box) && !body.level().noCollision(body, box.move(0, -DEEP, 0));
    }
}
