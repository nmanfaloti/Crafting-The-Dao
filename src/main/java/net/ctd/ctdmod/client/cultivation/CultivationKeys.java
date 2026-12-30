package net.ctd.ctdmod.client.cultivation;

import com.mojang.blaze3d.platform.InputConstants;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** La touche de la page de cultivation. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class CultivationKeys {
    public static final String NOM = "key.ctdmod.cultivation";
    /** « M » en AZERTY : à droite du L. */
    private static final KeyMapping PAGE = new KeyMapping(NOM, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
        InputConstants.KEY_SEMICOLON, "key.categories.ctdmod");

    private CultivationKeys() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(PAGE);
    }

    public static void ouvrir() {
        Minecraft.getInstance().setScreen(new CultivationScreen());
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        while (PAGE.consumeClick()) {
            if (Minecraft.getInstance().player != null) {
                ouvrir();
            }
        }
    }
}
