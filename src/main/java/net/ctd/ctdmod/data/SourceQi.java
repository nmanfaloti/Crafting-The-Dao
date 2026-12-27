package net.ctd.ctdmod.data;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * D'où vient le Qi que dépensent les flammes et les formations : de la {@link ReserveQi} dès qu'elle est ouverte, sans
 * faire reculer la cultivation. Avant Qi Gathering, c'est encore le Qi de cultivation : gratuit, un Mortel nourrirait une
 * formation sans fin.
 * <p>
 * Le combat a sa propre règle, voir {@link net.ctd.ctdmod.combat.CombatQi}.
 */
public final class SourceQi {

    private SourceQi() {
    }

    /** Tout ce que le joueur peut contenir. Valable des deux côtés, pour le joueur local côté client. */
    public static float max(Player player) {
        float reserve = ReserveQi.max(player);
        return reserve > 0 ? reserve : player.getData(CTDAttachments.CULTIVATION).maxQi();
    }

    /** Ce qu'il lui reste. Valable des deux côtés, pour le joueur local côté client. */
    public static float valeur(Player player) {
        return ReserveQi.max(player) > 0 ? ReserveQi.valeur(player) : player.getData(CTDAttachments.CULTIVATION).qi();
    }

    /** Prend ce qu'il y a, jusqu'à ce montant. Gratuit en mode créatif. */
    public static void prendre(ServerPlayer player, float montant) {
        if (montant <= 0 || player.hasInfiniteMaterials()) {
            return;
        }
        if (ReserveQi.max(player) > 0) {
            ReserveQi.prendre(player, montant);
        } else {
            CultivationUtil.modifyQi(player, -montant);
        }
    }

    /** Rend du Qi pris par {@link #prendre}. */
    public static void rendre(ServerPlayer player, float montant) {
        if (ReserveQi.max(player) > 0) {
            ReserveQi.rendre(player, montant);
        } else if (montant > 0) {
            CultivationUtil.modifyQi(player, montant);
        }
    }

    /** Coût exprimé en durée de méditation : la même part de ce que le joueur peut contenir que de son Qi de cultivation. */
    public static float pourDuree(Player player, double ticks) {
        CultivationData cultivation = player.getData(CTDAttachments.CULTIVATION);
        return GainQi.pourDuree(cultivation, ticks) / cultivation.maxQi() * max(player);
    }
}
