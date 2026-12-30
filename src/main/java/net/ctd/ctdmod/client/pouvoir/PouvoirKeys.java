package net.ctd.ctdmod.client.pouvoir;

import com.mojang.blaze3d.platform.InputConstants;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.flight.ArtifactFlight;
import net.ctd.ctdmod.network.PouvoirPayload;
import net.ctd.ctdmod.network.PouvoirPayload.Pouvoir;
import net.ctd.ctdmod.pouvoir.InventaireAme;
import net.ctd.ctdmod.pouvoir.PasEspace;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** Touches des pouvoirs de royaume. Le serveur vérifie tout, et dit au joueur ce qui manque. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class PouvoirKeys {

    /** À gauche du 1 : « ² » en AZERTY. */
    private static final KeyMapping INVENTAIRE_AME = touche(InventaireAme.TOUCHE, InputConstants.KEY_GRAVE);
    /** « W » en AZERTY : à côté des touches pour marcher. */
    private static final KeyMapping PAS_ESPACE = touche(PasEspace.TOUCHE, InputConstants.KEY_Z);
    /** « ; » en AZERTY : à droite du N. Avec Maj, il rentre dans l'inventaire. */
    private static final KeyMapping ARTEFACT_VOLANT = touche(ArtifactFlight.KEY, InputConstants.KEY_COMMA);

    private PouvoirKeys() {
    }

    private static KeyMapping touche(String nom, int code) {
        return new KeyMapping(nom, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, "key.categories.ctdmod");
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(INVENTAIRE_AME);
        event.register(PAS_ESPACE);
        event.register(ARTEFACT_VOLANT);
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        demander(INVENTAIRE_AME, Pouvoir.INVENTAIRE_AME);
        demander(PAS_ESPACE, Pouvoir.PAS_ESPACE);
        demander(ARTEFACT_VOLANT, Screen.hasShiftDown() ? Pouvoir.RANGER_ARTEFACT_VOLANT : Pouvoir.ARTEFACT_VOLANT);
    }

    private static void demander(KeyMapping touche, Pouvoir pouvoir) {
        while (touche.consumeClick()) {
            if (Minecraft.getInstance().player != null) {
                PacketDistributor.sendToServer(new PouvoirPayload(pouvoir));
            }
        }
    }
}
