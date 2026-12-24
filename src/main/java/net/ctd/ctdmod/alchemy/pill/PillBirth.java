package net.ctd.ctdmod.alchemy.pill;

import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.network.PillBirthPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a pill coming out of the pot does to those around: from the Heavenly grade, its wave pushes them back, harmlessly. */
public final class PillBirth {
    private static final double REACH = 7;
    private static final float WEAKEST = 0.35f;
    private static final float FROM_STORM = 0.45f;

    private PillBirth() {
    }

    /** Strength of the push, 0 for none. */
    public static float pushOf(PillBirthPayload birth) {
        return birth.grade() >= ItemGrade.HEAVENLY.level() ? WEAKEST + FROM_STORM * birth.storm() : 0;
    }

    public static void push(ServerLevel level, BlockPos pos, float strength) {
        if (strength <= 0) {
            return;
        }
        Vec3 center = pos.getCenter();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, REACH * 2, REACH * 2, REACH * 2))) {
            Vec3 away = entity.position().subtract(center).multiply(1, 0, 1);
            double near = 1 - away.length() / REACH;
            if (near > 0 && !entity.isSpectator()) {
                Vec3 push = away.normalize().scale(strength * (0.4 + 0.6 * near)).add(0, 0.18, 0);
                entity.push(push.x, push.y, push.z);
                entity.hurtMarked = true; // sends the movement to the players
            }
        }
    }
}
