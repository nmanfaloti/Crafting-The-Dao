package net.ctd.ctdmod.data;

import net.ctd.ctdmod.network.SyncCultivationPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Méthodes utilitaires pour manipuler les données de cultivation d'un joueur côté serveur.
 *
 * <p>Toute modification déclenche automatiquement un paquet de synchronisation vers le(s) client(s)
 * concernés.
 */
public final class CultivationUtil {

  private CultivationUtil() {
    // Classe utilitaire : pas d'instanciation.
  }

  /**
   * Modifie la quantité de Qi d'un joueur, applique la logique de montée de niveau avec seuil
   * évolutif (maxQi augmente à chaque niveau atteint), puis synchronise l'état auprès du client
   * ciblé.
   *
   * @param player joueur serveur concerné
   * @param delta variation de Qi (positive ou négative)
   */
  public static void modifyQi(ServerPlayer player, float delta) {
    CultivationData current = player.getData(CTDAttachments.CULTIVATION);

    float qi = current.qi() + delta;
    float maxQi = current.maxQi();
    int level = current.level();

    if (delta > 0.0F) {
      // Montées de sous-niveau : barre pleine -> +1 niveau, maxQi *= facteur ; le Qi actuel est
      // conservé.
      while (qi >= maxQi && level < CultivationSettings.MAX_SUBLEVEL) {
        level++;
        maxQi *= CultivationSettings.QI_MAX_GROWTH_FACTOR;
      }
    }

    // Clamp final pour s'assurer que le Qi reste dans [0, maxQi].
    qi = Mth.clamp(qi, 0.0F, maxQi);

    CultivationData updated = new CultivationData(qi, maxQi, level);

    if (!updated.equals(current)) {
      player.setData(CTDAttachments.CULTIVATION, updated);

      sendToClient(player, updated);

      int royaume = CultivationTier.getTierIndexFromSublevel(level);
      if (royaume > CultivationTier.getTierIndexFromSublevel(current.level())) {
        NeoForge.EVENT_BUS.post(new CultivationEvent.RoyaumeAtteint(player, royaume));
      } else if (level > current.level()
          && level == (CultivationSettings.TIER_TRIBULATION - 1) * CultivationSettings.PALIERS_PER_TIER) {
        // Dernier palier avant la Tribulation : le joueur a tout ce palier pour se préparer.
        player.displayClientMessage(Component.translatable("message.ctdmod.tribulation.warning"), false);
      }
    }
  }

  /**
   * Place le joueur au début d'un sous-niveau, puis synchronise. Ne diffuse pas d'événement.
   *
   * @param player joueur serveur concerné
   * @param level sous-niveau (1..56)
   */
  public static void setNiveau(ServerPlayer player, int level) {
    float maxQi = CultivationData.DEFAULT.maxQi()
        * (float) Math.pow(CultivationSettings.QI_MAX_GROWTH_FACTOR, level - 1);
    float qi = level == 1 ? 0.0F : maxQi / CultivationSettings.QI_MAX_GROWTH_FACTOR;
    player.setData(CTDAttachments.CULTIVATION, new CultivationData(qi, maxQi, level));
    syncCultivationToClient(player);
  }

  /**
   * Synchronise les données de cultivation du serveur vers le client.
   * À appeler au login pour que le HUD affiche immédiatement le bon niveau et Qi.
   *
   * @param player joueur serveur concerné
   */
  public static void syncCultivationToClient(ServerPlayer player) {
    sendToClient(player, player.getData(CTDAttachments.CULTIVATION));
  }

  /**
   * Envoie les données au client, s'il peut les recevoir (un joueur simulé, par exemple dans les
   * gametests, n'a pas de client).
   */
  private static void sendToClient(ServerPlayer player, CultivationData data) {
    if (player.connection == null || !player.connection.hasChannel(SyncCultivationPayload.TYPE)) {
      return;
    }
    PacketDistributor.sendToPlayer(player, new SyncCultivationPayload(data.qi(), data.maxQi(), data.level()));
  }

  /**
   * Réinitialise entièrement la cultivation d'un joueur à l'état par défaut, puis synchronise les
   * données vers le client.
   *
   * @param player joueur serveur concerné
   */
  public static void resetCultivation(ServerPlayer player) {
    CultivationData updated = CultivationData.DEFAULT;
    player.setData(CTDAttachments.CULTIVATION, updated);

    sendToClient(player, updated);
    NeoForge.EVENT_BUS.post(new CultivationEvent.Reinitialisee(player));
  }
}
