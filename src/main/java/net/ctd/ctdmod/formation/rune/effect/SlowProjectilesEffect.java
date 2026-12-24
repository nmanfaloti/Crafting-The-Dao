package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Slows the projectiles of the enemies in the zone, once for each of them. Overlapping zones do not add up.
 *
 * @param share of their speed they lose
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public record SlowProjectilesEffect(float share) implements RuneEffect {
    /** Saved on a projectile that was slowed. */
    private static final String TAG_SLOWED = CTDMod.MODID + ":slowed_by_formation";

    public static final MapCodec<SlowProjectilesEffect> CODEC = Codec.floatRange(0, 1).fieldOf("share")
            .xmap(SlowProjectilesEffect::new, SlowProjectilesEffect::share);

    @Override
    public MapCodec<SlowProjectilesEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("slow_projectiles", RuneEffect.number(share * strength * 100));
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Projectile projectile) || projectile.level().isClientSide()
                || projectile.isRemoved() || !hasMoved(projectile)) {
            return;
        }
        double lost = 0;
        for (ActiveFormation formation : FormationManager.at(projectile.level(), projectile.position())) {
            lost = Math.max(lost, shareLost(formation, projectile));
        }
        if (lost > 0 && !projectile.getPersistentData().getBoolean(TAG_SLOWED)) {
            projectile.getPersistentData().putBoolean(TAG_SLOWED, true);
            slow(projectile, Math.max(0, 1 - lost));
        }
    }

    /** Arrows can stay in a block for a long time. */
    private static boolean hasMoved(Projectile projectile) {
        return projectile.getX() != projectile.xo || projectile.getY() != projectile.yo
                || projectile.getZ() != projectile.zo;
    }

    private static double shareLost(ActiveFormation formation, Projectile projectile) {
        double share = formation.runes().effects(SlowProjectilesEffect.class)
                .mapToDouble(applied -> applied.effect().share() * applied.strength()).sum();
        return share > 0 && projectile.getOwner() instanceof LivingEntity shooter
                && FormationFriends.isEnemy(formation, shooter) ? share * formation.efficiency() : 0;
    }

    private static void slow(Projectile projectile, double kept) {
        projectile.setDeltaMovement(projectile.getDeltaMovement().scale(kept));
        projectile.hasImpulse = true; // Sends its new speed
        if (projectile instanceof AbstractHurtingProjectile fireball) {
            fireball.accelerationPower *= kept;
        }
    }
}
