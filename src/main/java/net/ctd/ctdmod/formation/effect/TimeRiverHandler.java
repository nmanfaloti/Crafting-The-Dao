package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.PlayerBrewedPotionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Teaches the owner of a {@link TimeRiverEffect} when a player takes what a machine made in its zone. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class TimeRiverHandler {
    private TimeRiverHandler() {
    }

    @SubscribeEvent
    public static void onSmelted(PlayerEvent.ItemSmeltedEvent event) {
        onTaken(event.getEntity());
    }

    @SubscribeEvent
    public static void onBrewed(PlayerBrewedPotionEvent event) {
        onTaken(event.getEntity());
    }

    private static void onTaken(Player player) {
        if (!player.level().isClientSide()) {
            FormationManager.at(player.level(), player.position()).stream()
                    .filter(formation -> formation.formation().effect() instanceof TimeRiverEffect)
                    .forEach(ActiveFormation::onUsed);
        }
    }
}
