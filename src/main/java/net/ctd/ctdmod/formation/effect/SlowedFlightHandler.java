package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Applies {@link CTDMobEffects#SLOWED} to the entities that do not move with their speed attribute, such as phantoms
 * and most bosses: they go back a part of the way they went.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class SlowedFlightHandler {
    private SlowedFlightHandler() {
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide()) {
            return;
        }
        MobEffectInstance slowed = entity.getEffect(CTDMobEffects.SLOWED);
        if (slowed != null && entity.getType().is(CTDMobEffects.IGNORES_SPEED)) {
            Vec3 way = new Vec3(entity.getX() - entity.xo, 0, entity.getZ() - entity.zo);
            Vec3 speed = entity.getDeltaMovement();
            entity.move(MoverType.SELF, way.scale(-CTDMobEffects.shareOf(slowed)));
            entity.setDeltaMovement(speed); // Whatever it met on the way back
        }
    }
}
