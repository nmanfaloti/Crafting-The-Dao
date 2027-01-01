package net.ctd.ctdmod.client.vfx;

import org.joml.Quaternionf;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.ctd.ctdmod.CTDClientMod;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.InnerWorldPresence;
import net.ctd.ctdmod.block.decor.CushionBlock;
import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.network.EtatMeditationPayload;
import net.ctd.ctdmod.network.MeditatePayload;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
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

    /** Au-delà, en blocs, l'aura n'est plus dessinée. */
    private static final double PORTEE_AURA = 64;

    private static final class Etat {
        final Player joueur;
        boolean active = true;
        /** Faux pour un joueur dans son monde intérieur : il a la pose, sans l'aura ni la lévitation. */
        final boolean medite;
        /** 0 : debout, 1 : assis ; au tick précédent et au tick courant. */
        float avant;
        float assise;
        /** Orientation du corps : assis, il ne tourne pas avec la souris ; sur un coussin, il suit le coussin. */
        float lacet;
        float corps;
        /** Ticks de méditation, au même rythme que le serveur : l'aura marque chaque gain de Qi. */
        int ticks;
        final Corps silhouette;
        final AuraMeditation aura;
        private final Dessin dessin;

        Etat(Player joueur, int royaume, boolean medite) {
            this.joueur = joueur;
            this.medite = medite;
            silhouette = Corps.de((AbstractClientPlayer) joueur);
            silhouette.jambes = JambesPliees.peau();
            silhouette.bras = BrasPlies.peau(((AbstractClientPlayer) joueur).getSkin().model() == PlayerSkin.Model.SLIM);
            aura = new AuraMeditation(royaume, silhouette);
            dessin = new Dessin(joueur.yBodyRot);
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
            if (e == null || e.joueur != joueur || !e.medite) {
                Etat avant = e;
                e = new Etat(joueur, p.royaume(), true);
                if (avant != null && avant.joueur == joueur) {
                    e.avant = avant.avant;
                    e.assise = avant.assise;
                }
                ETATS.put(p.entityId(), e);
            }
            e.active = true;
            e.ticks = p.depuis();
            e.aura.veine = p.veine();
            if (p.depuis() > 0) {
                e.avant = 1;
                e.assise = 1;
            }
        } else if (e != null && e.medite) {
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
        suivreMondesInterieurs(mc);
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

    /** Les autres joueurs partis dans leur monde intérieur s'assoient ; on ne se voit pas soi-même ainsi. */
    private static void suivreMondesInterieurs(Minecraft mc) {
        for (AbstractClientPlayer joueur : mc.level.players()) {
            Etat e = ETATS.get(joueur.getId());
            boolean assis = joueur != mc.player && InnerWorldPresence.isSitting(joueur);
            if (e != null && e.joueur == joueur && !e.medite) {
                e.active = assis;
            } else if (assis && (e == null || e.joueur != joueur)) {
                e = new Etat(joueur, 1, false);
                // Déjà assis quand on arrive à portée : son mouvement n'est pas rejoué.
                e.avant = e.assise = joueur.tickCount < TICKS_ENTREE ? 1 : 0;
                ETATS.put(joueur.getId(), e);
            }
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
        e.ticks++;
        e.avant = e.assise;
        e.assise = Mth.clamp(e.assise + (e.active ? 1F / TICKS_ENTREE : -1F / TICKS_SORTIE), 0, 1);
        if (e.active) {
            e.lacet = CushionBlock.turn(e.joueur, e.lacet);
        }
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

    /** Pli d'un coude, dans le bras. @param cote -1 à droite, 1 à gauche */
    public static Quaternionf coude(int cote, float assise) {
        return new Quaternionf().rotationZYX(0, cote * assise * PoseMeditation.COUDE_DEDANS, assise * PoseMeditation.COUDE_PLI);
    }

    /** Pli d'un genou, dans la jambe. @param cote -1 à droite, 1 à gauche */
    public static Quaternionf genou(int cote, float assise) {
        return new Quaternionf().rotationZ(assise * (cote < 0 ? -PoseMeditation.GENOU_DROIT : PoseMeditation.GENOU_GAUCHE));
    }

    private static float secondes(Etat e) {
        return (e.joueur.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)) / 20;
    }

    /** Respiration du joueur local, de -1 à 1 : l'interface respire avec son corps. */
    public static float souffle() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? 0
            : PoseMeditation.souffle((mc.player.tickCount + mc.getTimer().getGameTimeDeltaPartialTick(false)) / 20);
    }

    /** Hauteur affichée du joueur : le bassin descend au sol, puis lévite dans les hauts royaumes. */
    private static float hauteur(Etat e, float assise) {
        return (e.medite ? assise * e.aura.levitation(secondes(e)) : 0) - PoseMeditation.descente(assise);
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
            event.getPoseStack().translate(0, hauteur(ETATS.get(event.getEntity().getId()), assise), 0);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (assise(event.getEntity()) > 0) {
            event.getPoseStack().popPose();
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || ETATS.isEmpty()) {
            return;
        }
        Camera camera = event.getCamera();
        float partiel = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (Etat e : ETATS.values()) {
            float assise = assise(e.joueur);
            if (assise > 0 && e.medite && !e.joueur.isInvisible() && e.joueur.distanceToSqr(camera.getPosition()) < PORTEE_AURA * PORTEE_AURA) {
                e.dessin.placer(e.joueur.getPosition(partiel), camera.getPosition(), camera.getLeftVector(), camera.getUpVector());
                placerCorps(e, assise, partiel);
                Dessin.ouvrir();
                e.aura.dessiner(e.dessin, secondes(e), assise, depuisGain(e, partiel));
                Dessin.fermer();
            }
        }
    }

    private static void placerCorps(Etat e, float assise, float partiel) {
        Corps corps = e.silhouette;
        corps.repos();
        corps.modele.setupAnim((AbstractClientPlayer) e.joueur, 0, 0, e.joueur.tickCount + partiel, 0, 0);
        corps.jambes.placer(corps.modele, assise);
        corps.bras.placer(corps.modele, assise);
        corps.placer(e.corps, new Vec3(0, hauteur(e, assise), 0));
    }

    /** Secondes depuis le dernier gain de Qi, négatif s'il n'y en a pas encore eu ou si le joueur se relève. */
    private static float depuisGain(Etat e, float partiel) {
        long intervalle = CultivationSettings.MEDITATION_INTERVAL_TICKS;
        return !e.active || e.ticks < intervalle ? -1 : (e.ticks % intervalle + partiel) / 20;
    }
}
