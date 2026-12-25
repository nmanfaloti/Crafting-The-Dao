package net.ctd.ctdmod.formation.concealment;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Nobody acts from outside on what a concealment hides, but by shooting at it. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class ConcealmentHandler {
    private ConcealmentHandler() {
    }

    /** The monsters outside do not notice the players inside. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (!Concealments.isEmpty() && event.getNewAboutToBeSetTarget() instanceof ServerPlayer player
                && Concealments.in(player.level()).stream().anyMatch(one -> one.zone().contains(player.position())
                        && !one.zone().contains(event.getEntity().position()))) {
            event.setCanceled(true);
        }
    }

    /** A click on the fake terrain would reach the real block behind it. */
    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && Concealments.hides(player, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && Concealments.hides(player, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlaceBlock(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Concealments.hides(player, event.getPos())) {
            event.setCanceled(true);
        }
    }
}
