package net.ctd.ctdmod.client.village;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Those who salute now, hands joined before them. */
public final class Salutes {
    private static final int LASTS = 50;
    /** How long the hands take to come together, and to part. */
    private static final float MOVES = 6;
    private static final Map<Integer, Long> BEGUN = new HashMap<>();

    private Salutes() {
    }

    public static void begin(int entity) {
        if (Minecraft.getInstance().level != null) {
            BEGUN.values().removeIf(begun -> now() - begun > LASTS);
            BEGUN.put(entity, now());
        }
    }

    private static long now() {
        return Minecraft.getInstance().level.getGameTime();
    }

    /** @return from 0, not at all, to 1 */
    public static float of(Entity one, float partialTick) {
        Long begun = BEGUN.isEmpty() ? null : BEGUN.get(one.getId());
        if (begun == null || Minecraft.getInstance().level == null) {
            return 0;
        }
        float time = now() - begun + partialTick;
        return time < 0 ? 0 : Mth.clamp(Math.min(time, LASTS - time) / MOVES, 0, 1);
    }
}
