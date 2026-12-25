package net.ctd.ctdmod.formation.trap;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;

/** Who teleports leaves a {@link Labyrinth}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class LabyrinthHandler {
    private LabyrinthHandler() {
    }

    @SubscribeEvent
    public static void onPearl(EntityTeleportEvent.EnderPearl event) {
        ServerPlayer player = event.getPlayer();
        player.getExistingData(CTDAttachments.LABYRINTH_STAY)
                .flatMap(stay -> FormationCenter.runnerAt(player.level(), stay.core()))
                .filter(formation -> formation.isActive() && leaves(formation, event)
                        && player.getRandom().nextFloat() < LabyrinthEffect.pearlFailure(formation))
                .ifPresent(formation -> {
                    event.setCanceled(true);
                    FormationRunner.tell(player,
                            Component.translatable("message.ctdmod.formation.labyrinth.pearl_failed"));
                });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTeleport(EntityTeleportEvent event) {
        Entity entity = event.getEntity();
        entity.getExistingData(CTDAttachments.LABYRINTH_STAY)
                .flatMap(stay -> FormationCenter.runnerAt(entity.level(), stay.core()))
                .filter(formation -> !formation.isActive() || leaves(formation, event))
                .ifPresent(formation -> entity.removeData(CTDAttachments.LABYRINTH_STAY));
    }

    private static boolean leaves(ActiveFormation formation, EntityTeleportEvent event) {
        return !formation.shape().contains(event.getTarget());
    }

    /** Also called when our rifts take someone away in the same dimension. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTravel(EntityTravelToDimensionEvent event) {
        event.getEntity().getSelfAndPassengers().forEach(entity -> {
            if (entity.hasData(CTDAttachments.LABYRINTH_STAY)) {
                entity.removeData(CTDAttachments.LABYRINTH_STAY);
            }
        });
    }
}
