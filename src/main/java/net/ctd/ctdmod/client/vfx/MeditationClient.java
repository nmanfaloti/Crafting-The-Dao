package net.ctd.ctdmod.client.vfx;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.ctd.ctdmod.CTDClientMod;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.network.EtatMeditationPayload;
import net.ctd.ctdmod.network.MeditatePayload;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Joueurs en méditation côté client, d'après le serveur : touche, passage de debout à assis, orientation et caméra.
 * La pose elle-même est dans {@link PoseMeditation}. Changer de vue (F5) rend immédiatement la caméra.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class MeditationClient {

    /** Durées pour s'asseoir et pour se relever, en ticks. */
    private static final int TICKS_ENTREE = 16;
    private static final int TICKS_SORTIE = 10;

    private static final class Etat {
        final Player joueur;
        boolean active = true;
        /** 0 : debout, 1 : assis ; au tick précédent et au tick courant. */
        float avant;
        float assise;
        /** Orientation du corps : assis, il ne tourne pas avec la souris. */
        final float lacet;
        float corps;

        Etat(Player joueur) {
            this.joueur = joueur;
            lacet = joueur.yBodyRot;
            corps = lacet;
        }
    }

    private static final Map<Integer, Etat> ETATS = new HashMap<>();
    private static CameraType vueInitiale;
    private static boolean touche;

    private MeditationClient() {
    }

    /** Appelé à la réception du paquet, sur le fil de rendu. */
    public static void recevoir(EtatMeditationPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(p.entityId()) instanceof Player joueur)) {
            return;
        }
        Etat e = ETATS.get(p.entityId());
        if (p.active()) {
            if (e == null || e.joueur != joueur) {
                e = new Etat(joueur);
                ETATS.put(p.entityId(), e);
            }
            e.active = true;
            if (p.depuis() > 0) {
                e.avant = 1;
                e.assise = 1;
            }
        } else if (e != null) {
            e.active = false;
        }
        if (joueur == mc.player) {
            CTDClientState.setMeditating(p.active());
            if (p.active()) {
                prendreCamera(mc);
            } else {
                rendreCamera(mc);
            }
        }
    }

    private static void prendreCamera(Minecraft mc) {
        if (vueInitiale == null && mc.options.getCameraType() != CameraType.THIRD_PERSON_FRONT) {
            vueInitiale = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
    }

    private static void rendreCamera(Minecraft mc) {
        if (vueInitiale != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
            mc.options.setCameraType(vueInitiale);
        }
        vueInitiale = null;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            oublierTout(mc);
            return;
        }
        lireTouche();
        if (vueInitiale != null && mc.options.getCameraType() != CameraType.THIRD_PERSON_FRONT) {
            vueInitiale = null;
        }
        if (mc.isPaused()) {
            return;
        }
        for (Iterator<Etat> it = ETATS.values().iterator(); it.hasNext();) {
            Etat e = it.next();
            if (e.joueur.isRemoved() || e.joueur.level() != mc.level || !e.joueur.isAlive() || !e.active && e.assise == 0) {
                it.remove();
            } else {
                avancer(e);
            }
        }
        if (CTDClientState.isMeditating() && !ETATS.containsKey(mc.player.getId())) {
            CTDClientState.setMeditating(false);
            rendreCamera(mc);
        }
    }

    private static void oublierTout(Minecraft mc) {
        ETATS.clear();
        rendreCamera(mc);
        CTDClientState.setMeditating(false);
    }

    /** Un appui pour s'asseoir, un autre pour se lever ; garder la touche enfoncée ne relance rien. */
    private static void lireTouche() {
        boolean appui = false;
        while (CTDClientMod.MEDITATE_KEY.consumeClick()) {
            appui = true;
        }
        if (appui && !touche) {
            PacketDistributor.sendToServer(new MeditatePayload(!CTDClientState.isMeditating()));
        }
        touche = CTDClientMod.MEDITATE_KEY.isDown();
    }

    private static void avancer(Etat e) {
        e.avant = e.assise;
        e.assise = Mth.clamp(e.assise + (e.active ? 1F / TICKS_ENTREE : -1F / TICKS_SORTIE), 0, 1);
        // En se relevant, le corps se remet peu à peu dans l'axe du regard.
        e.joueur.yBodyRotO = e.corps;
        e.corps = e.active ? e.lacet : Mth.rotLerp(1 - e.assise, e.lacet, e.joueur.getYRot());
        e.joueur.yBodyRot = e.corps;
    }

    /** De 0 (debout) à 1 (assis), adouci ; 0 pour qui ne médite pas, ou dont on ne voit que les bras. */
    public static float assise(Entity entite) {
        if (ETATS.isEmpty()) {
            return 0;
        }
        Minecraft mc = Minecraft.getInstance();
        Etat e = ETATS.get(entite.getId());
        if (e == null || e.joueur != entite || entite == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {
            return 0;
        }
        return (float) Mth.smoothstep(Mth.lerp(mc.getTimer().getGameTimeDeltaPartialTick(false), e.avant, e.assise));
    }

    /** Appelé à la fin de l'animation de chaque modèle de joueur. */
    public static void poser(LivingEntity entite, PlayerModel<?> modele, float age) {
        float assise = assise(entite);
        if (assise > 0) {
            PoseMeditation.poser(modele, assise, age / 20);
        }
    }

    /** En dernier : si le rendu est annulé avant, l'événement Post n'est pas émis non plus. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        float assise = assise(event.getEntity());
        if (assise > 0) {
            event.getPoseStack().pushPose();
            event.getPoseStack().translate(0, -PoseMeditation.descente(assise), 0);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (assise(event.getEntity()) > 0) {
            event.getPoseStack().popPose();
        }
    }
}
