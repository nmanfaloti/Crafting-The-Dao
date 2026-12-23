package net.ctd.ctdmod.data;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Événements de cultivation, côté serveur, diffusés sur le bus de jeu après la mise à jour du joueur.
 * <p>
 * Ils permettent de réagir à une progression sans que {@link CultivationUtil} connaisse ceux qui l'écoutent.
 */
public abstract class CultivationEvent extends PlayerEvent {

    private final ServerPlayer joueur;

    protected CultivationEvent(ServerPlayer joueur) {
        super(joueur);
        this.joueur = joueur;
    }

    public ServerPlayer getJoueur() {
        return joueur;
    }

    /** Le joueur vient d'entrer dans un nouveau royaume en gagnant du Qi. */
    public static final class RoyaumeAtteint extends CultivationEvent {

        private final int royaume;

        public RoyaumeAtteint(ServerPlayer joueur, int royaume) {
            super(joueur);
            this.royaume = royaume;
        }

        /** Royaume atteint (2..20). */
        public int getRoyaume() {
            return royaume;
        }
    }

    /** La cultivation du joueur vient d'être remise à zéro. */
    public static final class Reinitialisee extends CultivationEvent {

        public Reinitialisee(ServerPlayer joueur) {
            super(joueur);
        }
    }
}
