package net.ctd.ctdmod.client.village;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.ctd.ctdmod.village.murim.block.SwayingEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Which blocks swing, and by how much. Only those near the camera do: the others are drawn with the ground, and cost nothing. A
 * block starts and ends its swing upright, so nothing is seen when it goes from one to the other.
 */
final class Wind {
    /** Blocks from the camera where the swing is full, where it is nothing, and where the block goes back to the ground. */
    private static final double FULL = 12;
    private static final double NONE = 24;
    private static final double LEAVE = 28;
    /** Ticks for a swing to grow, and between two looks at what is left behind. */
    private static final float GROW = 20;
    private static final int CHECK = 10;

    /** Those that swing, and since when. */
    private static final Map<SwayingEntity, Long> SWINGING = new LinkedHashMap<>();

    private Wind() {
    }

    /** From 0 to 1. Zero if the block is with the ground. */
    static float strength(SwayingEntity entity, Vec3 camera, float partialTick) {
        double distance = Math.sqrt(entity.getBlockPos().distToCenterSqr(camera));
        Long since = SWINGING.get(entity);
        long now = entity.getLevel().getGameTime();
        if (since == null) {
            if (distance > NONE) {
                return 0;
            }
            entity.swing(true);
            SWINGING.put(entity, now);
            return 0;
        }
        return Mth.clamp((now - since + partialTick) / GROW, 0, 1) * (float) Mth.clamp((NONE - distance) / (NONE - FULL), 0, 1);
    }

    static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (SWINGING.isEmpty() || minecraft.level != null && minecraft.level.getGameTime() % CHECK != 0) {
            return;
        }
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        for (Iterator<SwayingEntity> entities = SWINGING.keySet().iterator(); entities.hasNext();) {
            SwayingEntity entity = entities.next();
            if (entity.isRemoved() || entity.getLevel() != minecraft.level) {
                entities.remove();
            } else if (entity.getBlockPos().distToCenterSqr(camera) > LEAVE * LEAVE) {
                entity.swing(false);
                entities.remove();
            }
        }
    }
}
