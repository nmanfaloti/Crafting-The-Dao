package net.ctd.ctdmod.cultivation.flight;

import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Those whose flight ended in the air and who reach the ground unhurt. */
@EventBusSubscriber(modid = CTDMod.MODID)
final class SafeLanding {
    /** The slow fall lasts this long, and is given again when it is about to end. */
    private static final int SLOW_FALL = 20;
    private static final int RENEWAL = 10;

    /** Whether each of them comes down slowly. */
    private static final Map<ServerPlayer, Boolean> FALLING = new WeakHashMap<>();

    private SafeLanding() {
    }

    static void begin(ServerPlayer player, boolean isSlow) {
        if (!player.onGround()) {
            FALLING.put(player, isSlow);
        }
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && FALLING.containsKey(player)) {
            tick(player);
        }
    }

    static void tick(ServerPlayer player) {
        if (player.onGround() || player.isInWater() || player.getAbilities().flying || !player.isAlive()) {
            FALLING.remove(player);
        } else if (FALLING.get(player)) {
            MobEffectInstance current = player.getEffect(MobEffects.SLOW_FALLING);
            if (current == null || current.endsWithin(RENEWAL)) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW_FALL, 0, true, false, false));
            }
        }
    }

    @SubscribeEvent
    static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && FALLING.remove(player) != null) {
            event.setCanceled(true);
        }
    }
}
