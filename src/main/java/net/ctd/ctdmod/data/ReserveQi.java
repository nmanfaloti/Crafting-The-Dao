package net.ctd.ctdmod.data;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.ctd.ctdmod.network.SyncReservePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Réserve de Qi : ce que dépensent les techniques. Elle s'ouvre à Qi Gathering, grandit à chaque royaume et se remplit
 * seule, plus vite en méditant, mais pas juste après une dépense : en plein combat, elle reste un capital. Elle est distincte du Qi de {@link CultivationData}, qui fait monter de palier : utiliser
 * une technique ne fait pas reculer la cultivation.
 * <p>
 * Le combat et les compétences passent par {@link net.ctd.ctdmod.combat.CombatQi}, qui compte en parts de la réserve.
 * <p>
 * Seul le Qi manquant est gardé : une réserve neuve est pleine, et ce qu'un royaume ajoute arrive rempli.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class ReserveQi {

    private ReserveQi() {
    }

    /** Contenance, ou 0 avant Qi Gathering. Valable des deux côtés, pour le joueur local côté client. */
    public static float max(Player player) {
        return max(player.getData(CTDAttachments.CULTIVATION).level());
    }

    /** Contenance à ce sous-niveau (1..56) : chaque palier apporte sa part de ce qu'ajoute un royaume. */
    public static float max(int palier) {
        int ouverture = (CultivationTier.QI_GATHERING.getLevel() - 1) * CultivationSettings.PALIERS_PER_TIER + 1;
        int dernier = CultivationTier.values().length * CultivationSettings.PALIERS_PER_TIER;
        return palier < ouverture ? 0
            : CultivationSettings.RESERVE_BASE + (Math.min(palier, dernier) - ouverture) * CultivationSettings.RESERVE_PAR_ROYAUME / CultivationSettings.PALIERS_PER_TIER;
    }

    /** Qi disponible. Valable des deux côtés, pour le joueur local côté client. */
    public static float valeur(Player player) {
        return Math.max(0, max(player) - player.getData(CTDAttachments.RESERVE_MANQUANTE));
    }

    /**
     * Dépense du Qi de la réserve, ou rien du tout s'il n'y en a pas assez. Gratuit en mode créatif.
     *
     * @return vrai si la technique peut agir
     */
    public static boolean consommer(ServerPlayer player, float cout) {
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        float max = max(player);
        if (max == 0 || valeur(player) < cout) {
            return false;
        }
        prendre(player, cout);
        return true;
    }

    /** Prend ce qu'il y a, jusqu'à ce montant. */
    public static void prendre(ServerPlayer player, float montant) {
        if (montant <= 0 || max(player) == 0) {
            return;
        }
        changer(player, max(player) - valeur(player) + montant);
        player.setData(CTDAttachments.RESERVE_PAUSE, CultivationSettings.RESERVE_PAUSE_TICKS);
        synchroniser(player);
    }

    /** Rend du Qi, sans dépasser la contenance. */
    public static void rendre(ServerPlayer player, float montant) {
        if (montant > 0 && player.hasData(CTDAttachments.RESERVE_MANQUANTE)) {
            changer(player, max(player) - valeur(player) - montant);
            synchroniser(player);
        }
    }

    /** La réserve se remplit pendant un tick, côté serveur. */
    public static void remplir(ServerPlayer player, boolean enMeditation) {
        if (!player.hasData(CTDAttachments.RESERVE_MANQUANTE)) {
            return;
        }
        float max = max(player);
        int pause = player.getData(CTDAttachments.RESERVE_PAUSE);
        if (pause > 0 && !enMeditation && max > 0) {
            player.setData(CTDAttachments.RESERVE_PAUSE, pause - 1);
            return;
        }
        int duree = enMeditation
            ? CultivationSettings.RESERVE_TICKS_MEDITATION
            : CultivationSettings.RESERVE_TICKS_REPOS;
        changer(player, max - valeur(player) - max / duree);
        if (!player.hasData(CTDAttachments.RESERVE_MANQUANTE)
            || player.tickCount % CultivationSettings.RESERVE_SYNC_TICKS == 0) {
            synchroniser(player);
        }
    }

    /** Remplit la réserve comme le ferait ce nombre de ticks de repos. Attend elle aussi la fin de la pause. */
    public static void aider(ServerPlayer player, float ticks) {
        if (player.getData(CTDAttachments.RESERVE_PAUSE) == 0 || MeditationServerHandler.estEnMeditation(player)) {
            rendre(player, max(player) * ticks / CultivationSettings.RESERVE_TICKS_REPOS);
        }
    }

    private static void changer(ServerPlayer player, float manquante) {
        if (manquante <= 0) {
            player.removeData(CTDAttachments.RESERVE_MANQUANTE);
        } else {
            player.setData(CTDAttachments.RESERVE_MANQUANTE, Mth.clamp(manquante, 0, max(player)));
        }
    }

    /** Un joueur simulé, dans les gametests, n'a pas de client. */
    private static void synchroniser(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(SyncReservePayload.TYPE)) {
            float manquante = player.hasData(CTDAttachments.RESERVE_MANQUANTE) ? player.getData(CTDAttachments.RESERVE_MANQUANTE) : 0;
            PacketDistributor.sendToPlayer(player, new SyncReservePayload(manquante));
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive()) {
            remplir(player, MeditationServerHandler.estEnMeditation(player));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        renvoyer(event);
    }

    /** Le client recrée son joueur en réapparaissant et en changeant de dimension. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        renvoyer(event);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        renvoyer(event);
    }

    private static void renvoyer(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            synchroniser(player);
        }
    }
}
