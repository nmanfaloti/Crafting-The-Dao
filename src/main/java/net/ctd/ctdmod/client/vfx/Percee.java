package net.ctd.ctdmod.client.vfx;

import java.util.Map;
import java.util.Random;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;

/**
 * Transition vers un royaume : une sous-classe par royaume, créée par {@link PerceeClient}.
 * <p>
 * Le temps {@code t} est en secondes depuis le début. Le tracé se fait avec {@link #d}, dans le repère de la scène :
 * x vers la gauche du joueur (à droite de qui lui fait face), y vers son dos, z vers le haut, origine à ses pieds (il est suivi s'il se déplace).
 */
abstract class Percee {

    /** Un son : vanille ou enregistré, avec son volume et sa hauteur. */
    record Son(SoundEvent son, float volume, float hauteur) {
    }

    final Player joueur;
    final Random hasard;
    Dessin d;

    protected Percee(Player joueur, long graine) {
        this.joueur = joueur;
        this.hasard = new Random(graine);
    }

    /** Durée totale, en secondes. */
    abstract float duree();

    /** Sons à jouer, par tick depuis le début. */
    abstract Map<Integer, Son> sons();

    /**
     * Dessine une image. À l'entrée : mélange additif, faces des deux côtés, test de profondeur actif sans écriture.
     * Rétablir cet état après l'avoir changé.
     */
    abstract void dessiner(float t);

    /** Appelé à chaque tick, pour les particules du monde. */
    void tick(int tick) {
    }

    /** Voile de couleur plein écran (ARGB), pour le joueur concerné seulement ; 0 pour aucun. */
    int voile(float t) {
        return 0;
    }

    /** Secousse de la caméra du joueur concerné, de 0 à 1. */
    float secousse(float t) {
        return 0;
    }

    protected float entre(float a, float b) {
        return a + hasard.nextFloat() * (b - a);
    }
}
