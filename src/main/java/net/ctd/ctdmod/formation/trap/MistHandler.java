package net.ctd.ctdmod.formation.trap;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** The monsters in a {@link MistEffect} do not notice who is too far. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class MistHandler {
    private MistHandler() {
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        LivingEntity monster = event.getEntity();
        if (target == null || monster.level().isClientSide()) {
            return;
        }
        MistEffect.around(monster).ifPresent(mist -> {
            float sight = ((MistEffect) mist.formation().effect()).sightOf(mist);
            if (!monster.position().closerThan(target.position(), sight)) {
                event.setCanceled(true);
            }
        });
    }
}
