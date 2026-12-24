package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Slows down the projectiles of the enemies in the zones of the formations whose runes do it. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class EnemyProjectileHandler {
    /** A projectile only loses speed once in each zone. */
    private static final int ONCE = Integer.MAX_VALUE;

    private EnemyProjectileHandler() {
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Projectile projectile) || projectile.level().isClientSide()
                || projectile.getDeltaMovement().lengthSqr() == 0) {
            return;
        }
        for (ActiveFormation formation : FormationManager.at(projectile.level(), projectile.position())) {
            float kept = formation.runes().change(RuneValues.ENEMY_PROJECTILE_SPEED, 1, formation.efficiency());
            if (kept < 1 && projectile.getOwner() instanceof LivingEntity shooter
                    && FormationFriends.isEnemy(formation, shooter)
                    && Cooldowns.start(formation, projectile, "slowed", ONCE)) {
                projectile.setDeltaMovement(projectile.getDeltaMovement().scale(kept));
                projectile.hurtMarked = true; // Sends its new speed
            }
        }
    }
}
