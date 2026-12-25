package net.ctd.ctdmod.formation.source;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Tells the {@link SpiritSource}s about the monsters killed in their zone. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class SpiritSourceHandler {
    private SpiritSourceHandler() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide() || dead instanceof Player) {
            return;
        }
        for (ActiveFormation formation : FormationManager.at(dead.level(), dead.position())) {
            if (formation instanceof FormationRunner runner && runner.ticker() instanceof SpiritSource source
                    && FormationFriends.isEnemyEvenDead(formation, dead)) {
                source.onKill();
            }
        }
    }
}
