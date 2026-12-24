package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What the enemies in a zone do to others, with the runes that weaken them. Overlapping zones do not add up. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class WeakenedEnemiesHandler {
    private WeakenedEnemiesHandler() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide()) {
            return;
        }
        float factor = 1;
        for (ActiveFormation formation : FormationManager.at(attacker.level(), attacker.position())) {
            float here = formation.runes().change(RuneValues.ENEMY_DAMAGE, 1, formation.efficiency());
            if (here < factor && FormationFriends.isEnemy(formation, attacker)) {
                factor = here;
            }
        }
        event.setAmount(event.getAmount() * factor);
    }
}
