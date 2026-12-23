package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.meditation.MeditationQiGainEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Applies {@link QiGatheringEffect} to meditation. Overlapping zones do not add up: the best one counts. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class QiGatheringHandler {
    private QiGatheringHandler() {
    }

    @SubscribeEvent
    public static void onMeditationQiGain(MeditationQiGainEvent event) {
        Vec3 position = event.getEntity().position();
        ActiveFormation best = null;
        float bestMultiplier = 1f;
        for (ActiveFormation formation : FormationManager.at(event.getEntity().level(), position)) {
            if (formation.formation().effect() instanceof QiGatheringEffect effect) {
                float multiplier = effect.multiplierAt(formation, position);
                if (multiplier > bestMultiplier) {
                    best = formation;
                    bestMultiplier = multiplier;
                }
            }
        }
        if (best != null) {
            event.setAmount(event.getAmount() * bestMultiplier);
            best.onUsed();
        }
    }
}
