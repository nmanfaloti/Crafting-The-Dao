package net.ctd.ctdmod.cultivation;

import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Away from fights, the wounds of a cultivator close by themselves, see {@link CultivationGains.Recovery}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class BodyRecovery {
    private static final int SECOND = 20;

    /** The game time of the last blow each one gave or took. */
    private static final Map<ServerPlayer, Long> LAST_BLOW = new WeakHashMap<>();

    private BodyRecovery() {
    }

    @SubscribeEvent
    static void onDamage(LivingDamageEvent.Post event) {
        note(event.getEntity());
        note(event.getSource().getEntity());
    }

    private static void note(Entity fighter) {
        if (fighter instanceof ServerPlayer player) {
            LAST_BLOW.put(player, player.level().getGameTime());
        }
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % SECOND == 0 && player.isAlive() && player.isHurt()) {
            recover(player);
        }
    }

    /** What one second of it does. */
    public static void recover(ServerPlayer player) {
        CultivationGains.Recovery rules = CultivationGains.of(player.registryAccess()).recovery();
        Long last = LAST_BLOW.get(player);
        boolean isCalm = last == null || player.level().getGameTime() - last >= rules.calm();
        if (isCalm && CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level()) >= rules.realm()) {
            player.heal(rules.share() * player.getMaxHealth());
        }
    }
}
