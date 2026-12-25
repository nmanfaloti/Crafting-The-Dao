package net.ctd.ctdmod.formation.trap;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** The monsters that do not see far, in a {@link MistEffect} or because of a rune, do not notice who is too far. */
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
        if (!monster.position().closerThan(target.position(), sightOf(monster))) {
            event.setCanceled(true);
        }
    }

    private static float sightOf(LivingEntity monster) {
        float inMist = MistEffect.around(monster)
                .map(mist -> ((MistEffect) mist.formation().effect()).sightOf(mist)).orElse(Float.POSITIVE_INFINITY);
        return Math.min(inMist, monster.getExistingData(CTDAttachments.SIGHT_LIMITS)
                .map(limits -> limits.at(monster.level().getGameTime())).orElse(Float.POSITIVE_INFINITY));
    }
}
