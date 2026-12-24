package net.ctd.ctdmod.alchemy.flame;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Who is in their inner world, as the others see it: their body sits in meditation. It is only a pose: no Qi is gained,
 * and nothing that depends on meditation applies. The player themselves is told nothing.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class InnerWorldPresence {
    private InnerWorldPresence() {
    }

    public static void enter(ServerPlayer player) {
        player.setData(CTDAttachments.INNER_WORLD, canSit(player));
    }

    public static void leave(ServerPlayer player) {
        if (player.hasData(CTDAttachments.INNER_WORLD)) {
            player.removeData(CTDAttachments.INNER_WORLD);
        }
    }

    /** Whether the others must see this player sitting. */
    public static boolean isSitting(Player player) {
        return player.getExistingData(CTDAttachments.INNER_WORLD).orElse(false);
    }

    /** One cannot sit in the air, in the water or on a horse, but may come to the ground later. */
    private static boolean canSit(ServerPlayer player) {
        return MeditationServerHandler.peutMediter(player);
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(CTDAttachments.INNER_WORLD)
                && isSitting(player) != canSit(player)) {
            enter(player);
        }
    }
}
