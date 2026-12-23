package net.ctd.ctdmod.data;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Renvoie la cultivation au client quand celui-ci recrée son joueur (réapparition, changement de dimension) :
 * sinon le HUD retombe sur les valeurs par défaut jusqu'au prochain gain de Qi.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class CultivationSync {

    private CultivationSync() {
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CultivationUtil.syncCultivationToClient(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CultivationUtil.syncCultivationToClient(player);
        }
    }
}
