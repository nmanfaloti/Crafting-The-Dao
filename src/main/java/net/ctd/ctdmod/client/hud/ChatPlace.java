package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.hud.CombatHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/** Puts the last messages of the chat over the bars, that would mix with them. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class ChatPlace {
    /** From its usual place to over the bar of Qi. */
    private static final int OVER_BARS = 20;

    private ChatPlace() {
    }

    @SubscribeEvent
    static void onChat(CustomizeGuiOverlayEvent.Chat event) {
        // Once open, the game looks for what is clicked at the usual place
        if (!(Minecraft.getInstance().screen instanceof ChatScreen)) {
            event.setPosY(event.getPosY() - OVER_BARS - CombatHud.raise());
        }
    }
}
