package net.ctd.ctdmod.client.alchemy;

import net.ctd.ctdmod.alchemy.pill.JadeVialItem;
import net.ctd.ctdmod.network.CycleVialPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sneak + mouse wheel with a Jade Vial in the main hand chooses the pill swallowed next. */
public final class VialScroll {
    private VialScroll() {
    }

    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || Minecraft.getInstance().screen != null || !player.isShiftKeyDown()
                || !(player.getMainHandItem().getItem() instanceof JadeVialItem) || event.getScrollDeltaY() == 0) {
            return;
        }
        event.setCanceled(true);
        PacketDistributor.sendToServer(new CycleVialPayload(event.getScrollDeltaY() > 0 ? -1 : 1));
    }
}
