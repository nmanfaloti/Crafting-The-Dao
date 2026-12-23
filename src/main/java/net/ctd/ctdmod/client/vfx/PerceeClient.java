package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.network.PerceePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Transitions de royaume en cours côté client. Chacune attend la fin de la Tribulation du joueur. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class PerceeClient {

    private interface Fabrique {
        Percee creer(Player joueur, long graine);
    }

    /** Transition de chaque royaume atteint ; les autres royaumes n'en ont pas encore. */
    private static final Map<Integer, Fabrique> TRANSITIONS = Map.of(
        2, PerceeCorps::new,
        3, PerceeCondensation::new,
        4, PerceeFondation::new,
        5, PerceeNoyau::new);

    private static final class EnCours {
        final Percee percee;
        int tick = -1;

        EnCours(Percee percee) {
            this.percee = percee;
        }

        float temps(float partiel) {
            return (tick + partiel) / 20;
        }
    }

    private static final List<EnCours> EN_COURS = new ArrayList<>();

    private PerceeClient() {
    }

    /** Appelé à la réception du paquet, sur le fil de rendu. */
    public static void demarrer(PerceePayload p) {
        Minecraft mc = Minecraft.getInstance();
        Fabrique fabrique = TRANSITIONS.get(p.royaume());
        if (fabrique != null && mc.level != null && mc.level.getEntity(p.entityId()) instanceof Player joueur) {
            EN_COURS.removeIf(e -> e.percee.joueur == joueur);
            EN_COURS.add(new EnCours(fabrique.creer(joueur, p.graine())));
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (EN_COURS.isEmpty() || mc.isPaused()) {
            return;
        }
        EN_COURS.removeIf(e -> e.percee.joueur.isRemoved() || e.percee.joueur.level() != mc.level
            || !e.percee.joueur.isAlive() || e.temps(0) >= e.percee.duree());
        for (EnCours e : EN_COURS) {
            Player joueur = e.percee.joueur;
            if (e.tick < 0 && TribulationClient.estEnCours(joueur.getId())) {
                continue;
            }
            e.tick++;
            Percee.Son son = e.percee.sons().get(e.tick);
            if (son != null) {
                mc.level.playLocalSound(joueur.getX(), joueur.getY() + 1, joueur.getZ(), son.son(), SoundSource.PLAYERS,
                    son.volume(), son.hauteur(), false);
            }
            e.percee.tick(e.tick);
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
            if (p.d == null) {
                p.d = new Dessin(p.joueur.yBodyRot);
            }
            var camera = event.getCamera();
            p.d.placer(p.joueur.getPosition(partiel), camera.getPosition(), camera.getLeftVector(), camera.getUpVector());
            RenderSystem.enableBlend();
            Dessin.additif();
            RenderSystem.disableCull();
            RenderSystem.depthMask(false);
            RenderSystem.enableDepthTest();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            p.dessiner(e.temps(partiel));
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    /** Transition visible du joueur local, ou {@code null}. */
    private static EnCours locale() {
        for (EnCours e : EN_COURS) {
            if (e.tick >= 0 && e.percee.joueur == Minecraft.getInstance().player) {
                return e;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        EnCours e = locale();
        if (e != null) {
            int c = e.percee.voile(e.temps(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)));
            if (c >>> 24 != 0) {
                event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), c);
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        EnCours e = locale();
        if (e != null) {
            float s = e.percee.secousse(e.temps((float) event.getPartialTick()));
            if (s > .01F) {
                double h = System.nanoTime() / 1.0E9;
                event.setYaw(event.getYaw() + s * 1.6F * Mth.sin((float) (h * 71 % Mth.TWO_PI)));
                event.setPitch(event.getPitch() + s * 1.6F * Mth.sin((float) (h * 83 % Mth.TWO_PI)));
            }
        }
    }
}
