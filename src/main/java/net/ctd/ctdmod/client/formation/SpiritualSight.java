package net.ctd.ctdmod.client.formation;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.network.SightPayload;
import net.ctd.ctdmod.network.SightPayload.Sight;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** The entities that formations let the player see better, see {@link SightPayload}. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class SpiritualSight {
    /** For each sight, the time of the game when it ends for each entity, by network id. */
    private static final Map<Sight, Map<Integer, Long>> ENDS = new EnumMap<>(Sight.class);

    private SpiritualSight() {
    }

    public static void handle(SightPayload payload, Level level) {
        long time = level.getGameTime();
        Map<Integer, Long> ends = ENDS.computeIfAbsent(payload.sight(), sight -> new HashMap<>());
        ends.values().removeIf(end -> end < time);
        ends.merge(payload.entity(), time + payload.ticks(), Math::max);
    }

    /** Called for each entity at each frame. */
    public static boolean has(Entity entity, Sight sight) {
        Map<Integer, Long> ends = ENDS.get(sight);
        if (ends == null || ends.isEmpty() || !entity.level().isClientSide()) {
            return false;
        }
        Long end = ends.get(entity.getId());
        return end != null && entity.level().getGameTime() <= end;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ENDS.clear();
    }
}
