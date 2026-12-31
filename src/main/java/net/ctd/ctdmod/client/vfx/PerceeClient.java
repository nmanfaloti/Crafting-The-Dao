package net.ctd.ctdmod.client.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.network.PerceePayload;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;

/**
 * Transitions de royaume en cours côté client : rendu, sons, pose du joueur et plan cinématique.
 * Chacune attend la fin de la Tribulation du joueur. Changer de vue (F5) rend immédiatement la caméra.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class PerceeClient {

    private interface Fabrique {
        Percee creer(Player joueur, long graine);
    }

    /** Transition de chaque royaume atteint ; les autres royaumes n'en ont pas encore. */
    private static final Map<Integer, Fabrique> TRANSITIONS = Map.ofEntries(
        Map.entry(2, PerceeCorps::new),
        Map.entry(3, PerceeCondensation::new),
        Map.entry(4, PerceeFondation::new),
        Map.entry(5, PerceeNoyau::new),
        Map.entry(6, PerceeAme::new),
        Map.entry(7, PerceeFormation::new),
        Map.entry(8, PerceeMahayana::new),
        Map.entry(9, PerceeAscension::new),
        Map.entry(10, PerceeTranscendance::new),
        Map.entry(11, PerceeRaffinement::new),
        Map.entry(12, PerceeIntegration::new),
        Map.entry(13, PerceeFusion::new),
        Map.entry(14, PerceeDaoCeleste::new));

    private static final class EnCours {
        final Percee percee;
        int tick = -1;
        /** Orientation du corps au début : le repère de la caméra ne tourne pas avec la souris. */
        float lacet;

        EnCours(Percee percee) {
            this.percee = percee;
        }

        float temps(float partiel) {
            return (tick + partiel) / 20;
        }
    }

    private static final List<EnCours> EN_COURS = new ArrayList<>();
    private static CameraType vueInitiale;

    private PerceeClient() {
    }

    /** Appelé à la réception du paquet, sur le fil de rendu. */
    public static void demarrer(PerceePayload p) {
        Minecraft mc = Minecraft.getInstance();
        Fabrique fabrique = TRANSITIONS.get(p.royaume());
        if (fabrique != null && mc.level != null && mc.level.getEntity(p.entityId()) instanceof Player joueur) {
            EN_COURS.removeIf(e -> e.percee.joueur == joueur);
            Percee percee = fabrique.creer(joueur, p.graine());
            percee.corps = Corps.de((AbstractClientPlayer) joueur);
            EN_COURS.add(new EnCours(percee));
        }
    }

    /** Après la Tribulation : elle rend la caméra au même tick, sans image intermédiaire. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (EN_COURS.isEmpty() && vueInitiale == null || mc.isPaused()) {
            return;
        }
        EN_COURS.removeIf(e -> {
            boolean finie = e.percee.joueur.isRemoved() || e.percee.joueur.level() != mc.level || !e.percee.joueur.isAlive() || e.temps(0) >= e.percee.duree();
            if (finie) {
                e.percee.joueur.noCulling = false;
            }
            return finie;
        });
        for (EnCours e : EN_COURS) {
            Player joueur = e.percee.joueur;
            if (e.tick < 0 && TribulationClient.estEnCours(joueur.getId())) {
                continue;
            }
            if (++e.tick == 0) {
                e.percee.d = new Dessin(joueur.yBodyRot);
                e.lacet = joueur.yBodyRot;
                // affiché loin au-dessus de sa position réelle, il serait cru hors champ
                joueur.noCulling = true;
                if (joueur == mc.player && vueInitiale == null) {
                    vueInitiale = mc.options.getCameraType();
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                }
            }
            Percee.Son son = e.percee.sons().get(e.tick);
            if (son != null) {
                mc.level.playLocalSound(joueur.getX(), joueur.getY() + 1, joueur.getZ(), son.son(), SoundSource.PLAYERS,
                    son.volume(), son.hauteur(), false);
            }
            e.percee.tick(e.tick);
        }
        if (vueInitiale != null) {
            boolean changee = mc.options.getCameraType() != CameraType.THIRD_PERSON_FRONT;
            if (changee || cinematique() == null) {
                if (!changee) {
                    mc.options.setCameraType(vueInitiale);
                }
                vueInitiale = null;
            }
        }
    }

    /** Transition d'un joueur déjà commencée, ou {@code null}. */
    private static EnCours de(Entity joueur) {
        for (EnCours e : EN_COURS) {
            if (e.tick >= 0 && e.percee.joueur == joueur) {
                return e;
            }
        }
        return null;
    }

    /** Transition du joueur local, tant que le plan cinématique est actif (aura résiduelle comprise). */
    private static EnCours cinematique() {
        EnCours e = de(Minecraft.getInstance().player);
        return vueInitiale == null ? null : e;
    }

    private static float partiel() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    /** Appelé à la fin de l'animation de chaque modèle de joueur. */
    public static void poser(LivingEntity entite, PlayerModel<?> modele) {
        EnCours e = de(entite);
        if (e != null) {
            e.percee.poser(modele, e.temps(partiel()));
            Corps.habiller(modele);
        }
    }

    private static void placerCorps(EnCours e, float partiel) {
        AbstractClientPlayer joueur = (AbstractClientPlayer) e.percee.joueur;
        float lacet = Mth.rotLerp(partiel, joueur.yBodyRotO, joueur.yBodyRot);
        float tete = Mth.wrapDegrees(Mth.rotLerp(partiel, joueur.yHeadRotO, joueur.yHeadRot) - lacet);
        Corps corps = e.percee.corps;
        corps.repos();
        corps.modele.setupAnim(joueur, 0, 0, joueur.tickCount + partiel, tete, joueur.getViewXRot(partiel));
        corps.placer(lacet, decalage(e, e.temps(partiel)));
    }

    /** Écart, dans le monde, entre le joueur affiché et sa position réelle. */
    private static Vec3 decalage(EnCours e, float t) {
        Vector3f v = new Vector3f();
        e.percee.deplacer(t, v);
        return e.percee.d.monde(Vec3.ZERO, v.x, v.y, e.percee.elevation(t));
    }

    /** Opacité du corps d'un joueur en transition, 1 en dehors. */
    public static float opacite(Entity entite) {
        EnCours e = de(entite);
        return e == null ? 1 : e.percee.opacite(e.temps(partiel()));
    }

    /** Fermeture des paupières d'un joueur en transition, 0 en dehors. */
    static float paupieres(Entity entite) {
        EnCours e = de(entite);
        return e == null ? 0 : e.percee.paupieres(e.temps(partiel()));
    }

    /** Vrai si l'ombre du joueur, dessinée à sa position réelle, ne serait pas sous ses pieds. */
    public static boolean sansOmbre(Entity entite) {
        EnCours e = de(entite);
        if (e == null) {
            return false;
        }
        float t = e.temps(partiel());
        return !e.percee.visible(t) || e.percee.opacite(t) < .5F || decalage(e, t).horizontalDistanceSqr() > .01;
    }

    /** Le joueur est affiché ailleurs, ou caché ; sa position réelle ne change pas. Annulé, le rendu n'émet pas l'événement Post. */
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        EnCours e = de(event.getEntity());
        if (e != null) {
            float t = e.temps(event.getPartialTick());
            if (!e.percee.visible(t)) {
                event.setCanceled(true);
                return;
            }
            Vec3 v = decalage(e, t);
            event.getPoseStack().pushPose();
            event.getPoseStack().translate(v.x, v.y, v.z);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (de(event.getEntity()) != null) {
            event.getPoseStack().popPose();
        }
    }

    @SubscribeEvent
    public static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        EnCours e = cinematique();
        if (e != null) {
            float partiel = (float) event.getCamera().getPartialTickTime();
            float t = e.temps(partiel);
            Percee.Cadre cadre = e.percee.cadre(t);
            Vector3f vise = new Vector3f();
            e.percee.viser(t, vise);
            event.getCamera().setPosition(e.percee.d.monde(e.percee.joueur.getPosition(partiel), vise.x, vise.y, cadre.hauteur()));
            event.setDistance(cadre.distance());
        }
    }

    /** Accorde l'horizon au ciel de la transition. */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        for (EnCours e : EN_COURS) {
            int c = e.tick < 0 ? 0 : e.percee.brume(e.temps((float) event.getPartialTick()));
            float a = (c >>> 24) / 255F;
            event.setRed(Mth.lerp(a, event.getRed(), (c >> 16 & 0xFF) / 255F));
            event.setGreen(Mth.lerp(a, event.getGreen(), (c >> 8 & 0xFF) / 255F));
            event.setBlue(Mth.lerp(a, event.getBlue(), (c & 0xFF) / 255F));
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            return;
        }
        float partiel = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (EnCours e : EN_COURS) {
            if (e.tick < 0) {
                continue;
            }
            Percee p = e.percee;
            var camera = event.getCamera();
            p.d.placer(p.joueur.getPosition(partiel), camera.getPosition(), camera.getLeftVector(), camera.getUpVector());
            p.premierePersonne = camera.getEntity() == p.joueur && !camera.isDetached();
            placerCorps(e, partiel);
            Dessin.ouvrir();
            p.dessiner(e.temps(partiel));
            Dessin.fermer();
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        EnCours e = de(Minecraft.getInstance().player);
        if (e != null) {
            int c = e.percee.voile(e.temps(partiel()));
            if (c >>> 24 != 0) {
                event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), c);
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        EnCours e = de(Minecraft.getInstance().player);
        if (e != null) {
            if (e == cinematique()) {
                Percee.Cadre cadre = e.percee.cadre(e.temps((float) event.getPartialTick()));
                // vue de face : Minecraft retourne ensuite la caméra (lacet + 180°, tangage opposé)
                event.setYaw(e.lacet + cadre.lacet());
                event.setPitch(-cadre.tangage());
            }
            float s = e.percee.secousse(e.temps((float) event.getPartialTick()));
            if (s > .01F) {
                double h = System.nanoTime() / 1.0E9;
                event.setYaw(event.getYaw() + s * 1.6F * Mth.sin((float) (h * 71 % Mth.TWO_PI)));
                event.setPitch(event.getPitch() + s * 1.6F * Mth.sin((float) (h * 83 % Mth.TWO_PI)));
            }
        }
    }
}
