package net.ctd.ctdmod.client.vfx;

import static net.ctd.ctdmod.client.vfx.Courbe.doux;

import java.util.Map;
import java.util.Random;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Transition vers un royaume : une sous-classe par royaume, créée par {@link PerceeClient}.
 * <p>
 * Le temps {@code t} est en secondes depuis le début. Le tracé se fait avec {@link #d}, dans le repère de la scène :
 * x vers la gauche du joueur (à droite de qui lui fait face), y vers son dos, z vers le haut, origine à ses pieds (il est suivi s'il se déplace).
 */
abstract class Percee {

    /** Durée de l'aura résiduelle, après la mise en scène ; la caméra reste face au joueur jusqu'au bout. */
    static final float AURA = 2.5F;

    /**
     * Plan de caméra en troisième personne, de face.
     *
     * @param lacet    angle autour du joueur, en degrés (0 : de face)
     * @param tangage  positif : la caméra regarde vers le bas
     * @param distance distance au point visé, en blocs
     * @param hauteur  hauteur du point visé au-dessus des pieds
     */
    record Cadre(float lacet, float tangage, float distance, float hauteur) {
    }

    /** Un son : vanille ou enregistré, avec son volume et sa hauteur. */
    record Son(SoundEvent son, float volume, float hauteur) {
    }

    final Player joueur;
    final Random hasard;
    Dessin d;
    /** Position des membres du joueur et silhouettes ; à jour avant chaque {@link #dessiner}. */
    Corps corps;
    /** Vrai si la caméra est dans la tête du joueur : ne rien dessiner alors sur son corps ni contre son visage. */
    boolean premierePersonne;

    protected Percee(Player joueur, long graine) {
        this.joueur = joueur;
        this.hasard = new Random(graine);
    }

    /** Durée totale en secondes, aura résiduelle comprise ({@link #AURA}). */
    abstract float duree();

    /** Sons à jouer, par tick depuis le début. */
    abstract Map<Integer, Son> sons();

    /**
     * Dessine une image. À l'entrée : mélange additif, faces des deux côtés, test de profondeur actif sans écriture.
     * Rétablir cet état après l'avoir changé.
     */
    abstract void dessiner(float t);

    /** Fin de la mise en scène : la caméra s'arrête face au joueur, seule l'aura résiduelle continue. */
    final float finScene() {
        return duree() - AURA;
    }

    /** Léger travelling circulaire, qui revient de face à la fin. */
    Cadre cadre(float t) {
        float fin = finScene();
        return new Cadre(doux(t, 0, 0, fin * .25F, -24, fin * .8F, 26, fin, 0), doux(t, 0, 8, fin * .4F, 12, fin, 8),
            doux(t, 0, 4, fin * .3F, 5.5F, fin * .85F, 5.5F, fin, 4), 1.1F + elevation(t));
    }

    /** Hauteur à laquelle le joueur est affiché au-dessus du sol ; sa position réelle ne change pas. */
    float elevation(float t) {
        return 0;
    }

    /**
     * Déplacement horizontal du joueur affiché, dans le repère de la scène ; sa position réelle ne change pas.
     * Doit valoir zéro au début et à la fin.
     */
    void deplacer(float t, Vector3f sortie) {
        sortie.zero();
    }

    /** Point visé par la caméra, à l'horizontale, dans le repère de la scène : par défaut la position réelle du joueur. */
    void viser(float t, Vector3f sortie) {
        sortie.zero();
    }

    /**
     * Opacité du corps du joueur. Sous 1, son armure et ses objets ne sont plus dessinés ; sous 0,1, Minecraft ne trace plus rien :
     * utiliser alors {@link #visible}.
     */
    float opacite(float t) {
        return 1;
    }

    /** Faux pour cacher le joueur ; ses silhouettes restent traçables. */
    boolean visible(float t) {
        return true;
    }

    /**
     * Modifie la pose du joueur et de ses silhouettes (rotations en radians, par exemple {@code m.rightArm.xRot}).
     * Partir des valeurs présentes et y revenir en fondu : c'est l'animation habituelle du joueur.
     */
    void poser(PlayerModel<?> m, float t) {
    }

    /** Fermeture des paupières du joueur : 0 pour des yeux ouverts, 1 pour des yeux clos. */
    float paupieres(float t) {
        return 0;
    }

    /** Couleur du ciel à l'horizon (ARGB, l'alpha donne la force du mélange) ; 0 pour aucune. */
    int brume(float t) {
        return 0;
    }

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
