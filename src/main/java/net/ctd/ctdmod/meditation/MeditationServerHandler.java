package net.ctd.ctdmod.meditation;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.neoforged.neoforge.common.NeoForge;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.GainQi;
import net.ctd.ctdmod.data.VeinesSpirituelles;
import net.ctd.ctdmod.network.EtatMeditationPayload;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gère l'état de méditation côté serveur : lui seul décide qui médite, le fait savoir à tous ceux qui voient le joueur,
 * et attribue le Qi à intervalle. Bouger, prendre un coup ou quitter le sol interrompt la méditation.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class MeditationServerHandler {

    /** Temps laissé au joueur pour finir de s'arrêter, en ticks. */
    private static final int REPIT = 10;

    /** Carré de l'écart toléré, en blocs, avec la place où le joueur s'est assis. */
    private static final double ECART_MAX_SQ = .04;

    private static final Map<UUID, MeditationState> STATE_BY_PLAYER = new ConcurrentHashMap<>();

    private MeditationServerHandler() {
    }

    /**
     * Commence ou arrête la méditation du joueur, si sa situation le permet.
     * Appelé par le handler du paquet {@link net.ctd.ctdmod.network.MeditatePayload}.
     */
    public static void setMeditating(ServerPlayer player, boolean active) {
        if (!active) {
            arreter(player);
        } else if (!peutMediter(player)) {
            player.displayClientMessage(Component.translatable("message.ctdmod.meditation.impossible"), true);
        } else if (STATE_BY_PLAYER.putIfAbsent(player.getUUID(), new MeditationState(player.position(), 0)) == null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, etat(player, true, 0));
            if (VeinesSpirituelles.estProche(player)) {
                player.displayClientMessage(Component.translatable("message.ctdmod.meditation.spirit_vein"), true);
                VeinesSpirituelles.afficherCourants(player);
            }
        }
    }

    public static boolean estEnMeditation(Player player) {
        return STATE_BY_PLAYER.containsKey(player.getUUID());
    }

    private static void arreter(ServerPlayer player) {
        if (STATE_BY_PLAYER.remove(player.getUUID()) != null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, etat(player, false, 0));
        }
    }

    private static EtatMeditationPayload etat(ServerPlayer player, boolean active, int depuis) {
        int royaume = CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level());
        return new EtatMeditationPayload(player.getId(), active, depuis, royaume, active && VeinesSpirituelles.estProche(player));
    }

    /** Vrai si le joueur peut être assis là où il est. */
    public static boolean peutMediter(ServerPlayer player) {
        return player.onGround() && peutResterAssis(player);
    }

    private static boolean peutResterAssis(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger()
            && player.getPose() == Pose.STANDING && !EpreuveTribulation.estEnCours(player);
    }

    /**
     * Appelé chaque tick côté serveur pour chaque joueur : interrompt la méditation si besoin,
     * sinon accorde du Qi à chaque intervalle.
     */
    public static void tick(ServerPlayer player) {
        MeditationState state = STATE_BY_PLAYER.get(player.getUUID());
        if (state == null) {
            return;
        }
        // La position, et non deltaMovement : le serveur ne connaît pas la vitesse d'un joueur qui marche.
        Vec3 place = state.ticks < REPIT ? player.position() : state.place;
        // Placé sur un coussin, le client se dit en l'air un instant : le sol ne compte qu'après le répit.
        if (!peutResterAssis(player) || state.ticks >= REPIT && !player.onGround() || player.position().distanceToSqr(place) > ECART_MAX_SQ) {
            arreter(player);
            return;
        }
        int ticks = state.ticks + 1;
        STATE_BY_PLAYER.put(player.getUUID(), new MeditationState(place, ticks));
        if (ticks % CultivationSettings.MEDITATION_INTERVAL_TICKS == 0) {
            MeditationGainEvent gain = NeoForge.EVENT_BUS.post(
                    new MeditationGainEvent(player, GainQi.meditation(player)));
            CultivationUtil.modifyQi(player, gain.getGain());
            VeinesSpirituelles.afficherCourants(player);
        }
    }

    /**
     * Retire l'état de méditation du joueur (appelé à la déconnexion).
     */
    public static void remove(Player player) {
        STATE_BY_PLAYER.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onDegats(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0) {
            arreter(player);
        }
    }

    /** Un joueur qui arrive à portée voit aussitôt ceux qui méditent déjà. */
    @SubscribeEvent
    public static void onVu(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer cible && event.getEntity() instanceof ServerPlayer temoin) {
            MeditationState state = STATE_BY_PLAYER.get(cible.getUUID());
            if (state != null) {
                PacketDistributor.sendToPlayer(temoin, etat(cible, true, state.ticks));
            }
        }
    }

    /**
     * @param place endroit où le joueur s'est assis
     * @param ticks durée de la méditation
     */
    private record MeditationState(Vec3 place, int ticks) {
    }
}
