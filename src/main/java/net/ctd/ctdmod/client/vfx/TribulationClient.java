package net.ctd.ctdmod.client.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.network.TribulationPayload;
import net.ctd.ctdmod.tribulation.Tribulation;
import net.ctd.ctdmod.tribulation.TribulationBlessing;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Tribulations en cours côté client : rendu, sons, flash, et plan cinématique pour le joueur concerné.
 * Changer de vue (F5) pendant l'effet rend immédiatement la main au joueur.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class TribulationClient {

    /** Au-delà de cette distance (en blocs), ni flash ni secousse. */
    private static final double PORTEE_ECRAN = 48;

    /** Image de la scène à laquelle démarre chaque son. */
    private static final Map<Integer, String> SONS = Map.of(
        15, "qi", 80, "dao", 146, "nuee", 177, "oeil", 226, "chatiment", 236, "ascension", 252, "lotus");

    /** Volume et hauteur du tonnerre pour chacun des {@link Tribulation#ECLAIRS_FRAPPANTS}. */
    private static final float[][] COUPS = {
        {.75F, 1}, {.5F, 1.08F}, {.7F, .94F}, {.5F, 1.05F}, {.75F, .97F}, {.6F, 1.1F}
    };

    private static final List<TribulationVfx> EN_COURS = new ArrayList<>();
    private static CameraType vueInitiale;
    private static TribulationBlessing benedictionLocale = TribulationBlessing.NONE;

    private TribulationClient() {
    }

    /** Appelé à la réception du paquet, sur le fil de rendu. */
    public static void demarrer(TribulationPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || EN_COURS.stream().anyMatch(t -> t.joueur == p.entityId())) {
            return;
        }
        EN_COURS.add(new TribulationVfx(mc.level, p.entityId(), new Vec3(p.x(), p.y(), p.z()), p.yaw(), p.graine()));
        if (p.entityId() == mc.player.getId()) {
            benedictionLocale = p.benediction();
        }
        if (p.entityId() == mc.player.getId() && vueInitiale == null) {
            vueInitiale = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
    }

    /** Interrompt l'effet d'un joueur ; {@link #onTick} rend ensuite la caméra. */
    public static void arreter(int joueur) {
        EN_COURS.removeIf(t -> t.joueur == joueur);
    }

    static boolean estEnCours(int joueur) {
        return du(joueur) != null;
    }

    /** Ticks écoulés de la Tribulation du joueur local, ou -1 s'il n'en subit pas. */
    public static float tickLocal() {
        LocalPlayer joueur = Minecraft.getInstance().player;
        TribulationVfx t = joueur == null ? null : du(joueur.getId());
        return t == null ? -1 : Math.max(0, (t.image(partiel()) - 1) / 1.5F);
    }

    /** Protection des pilules pendant la Tribulation du joueur local. */
    public static TribulationBlessing benedictionLocale() {
        return benedictionLocale;
    }

    private static TribulationVfx du(int joueur) {
        for (TribulationVfx t : EN_COURS) {
            if (t.joueur == joueur) {
                return t;
            }
        }
        return null;
    }

    /** Tribulation du joueur local, tant que le plan cinématique est actif. */
    private static TribulationVfx cinematique() {
        LocalPlayer joueur = Minecraft.getInstance().player;
        return vueInitiale == null || joueur == null ? null : du(joueur.getId());
    }

    private static float partiel() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (EN_COURS.isEmpty() && vueInitiale == null || mc.isPaused()) {
            return;
        }
        EN_COURS.removeIf(t -> t.monde != mc.level || t.finie());
        for (TribulationVfx t : EN_COURS) {
            sons(t, Math.round((t.image(0) - 1) / 1.5F));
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

    /** Joue les sons prévus à ce tick : ils sont calés sur les images de la scène. */
    private static void sons(TribulationVfx t, int tick) {
        SONS.forEach((image, nom) -> {
            if (Tribulation.versTick(image) == tick) {
                son(t, nom, nom.equals("nuee") || nom.equals("oeil") ? .7F : 1, 1);
            }
        });
        // Quelques coups seulement, tous différents : un son par éclair ferait une rafale mécanique.
        for (int i = 0; i < COUPS.length; i++) {
            if (Tribulation.TICKS_FOUDRE[Tribulation.ECLAIRS_FRAPPANTS[i]] == tick) {
                son(t, "foudre", COUPS[i][0], COUPS[i][1]);
            }
        }
    }

    private static void son(TribulationVfx t, String nom, float volume, float hauteur) {
        SoundEvent son = SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "tribulation." + nom));
        t.monde.playLocalSound(t.base.x, t.base.y + 1, t.base.z, son, SoundSource.PLAYERS, volume, hauteur, false);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || EN_COURS.isEmpty()) {
            return;
        }
        float partiel = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float portee = Minecraft.getInstance().gameRenderer.getRenderDistance() * 1.25F;
        for (TribulationVfx t : EN_COURS) {
            t.dessiner(partiel, event.getCamera(), portee);
        }
    }

    /** Le joueur s'élève visuellement ; sa position réelle ne change pas. */
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        TribulationVfx t = du(event.getEntity().getId());
        if (t != null) {
            event.getPoseStack().pushPose();
            event.getPoseStack().translate(0, TribulationVfx.levitation(t.image(event.getPartialTick())), 0);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (du(event.getEntity().getId()) != null) {
            event.getPoseStack().popPose();
        }
    }

    @SubscribeEvent
    public static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        TribulationVfx t = cinematique();
        if (t != null) {
            float f = t.image((float) event.getCamera().getPartialTickTime());
            event.getCamera().setPosition(t.base.add(0, TribulationVfx.hauteurVisee(f), 0));
            event.setDistance(TribulationVfx.recul(f));
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Vec3 oeil = event.getCamera().getPosition();
        TribulationVfx t = cinematique();
        if (t != null) {
            float f = t.image((float) event.getPartialTick());
            // vue de face : Minecraft retourne ensuite la caméra (lacet + 180°, tangage opposé)
            event.setYaw(t.yaw + TribulationVfx.derive(f));
            event.setPitch(-TribulationVfx.tangage(f));
        }
        float s = 0;
        for (TribulationVfx v : EN_COURS) {
            double loin = v.base.distanceTo(oeil);
            s += TribulationVfx.secousse(v.image((float) event.getPartialTick())) * (float) Math.max(0, 1 - loin / PORTEE_ECRAN);
        }
        if (s > .01F) {
            double h = System.nanoTime() / 1.0E9;
            event.setYaw(event.getYaw() + s * 1.6F * (float) Math.sin(h * 71));
            event.setPitch(event.getPitch() + s * 1.6F * (float) Math.sin(h * 83 + 1));
            event.setRoll(event.getRoll() + s * (float) Math.sin(h * 59 + 2));
        }
    }

    /** Accorde le brouillard de l'horizon au ciel de l'effet. */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        for (TribulationVfx t : EN_COURS) {
            float f = t.image((float) event.getPartialTick());
            float sombre = TribulationVfx.sombre(f);
            float dore = TribulationVfx.dore(f);
            event.setRed(Mth.lerp(dore, Mth.lerp(sombre, event.getRed(), .11F), 1));
            event.setGreen(Mth.lerp(dore, Mth.lerp(sombre, event.getGreen(), .06F), .79F));
            event.setBlue(Mth.lerp(dore, Mth.lerp(sombre, event.getBlue(), .20F), .52F));
        }
    }

    /** Flash doré plein écran au moment de l'ascension. */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        Vec3 oeil = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        for (TribulationVfx t : EN_COURS) {
            float a = TribulationVfx.flash(t.image(partiel())) * (float) Mth.clamp(2 - 2 * t.base.distanceTo(oeil) / PORTEE_ECRAN, 0, 1);
            if (a > 0) {
                event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), Dessin.argb(0xFFDD96, a));
            }
        }
    }
}
