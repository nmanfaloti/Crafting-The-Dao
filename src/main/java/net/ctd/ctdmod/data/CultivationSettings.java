package net.ctd.ctdmod.data;

/**
 * Constantes de réglage pour le système de cultivation (Qi, niveaux et HUD).
 * <p>
 * Centralise les valeurs afin de faciliter les futurs ajustements et la
 * potentielles intégration avec la configuration du mod.
 */
public final class CultivationSettings {

    /** Nombre de paliers par tier : Early, Mid, Late, Peak. */
    public static final int PALIERS_PER_TIER = 4;

    /**
     * Sous-niveau maximum : 14 tiers × 4 paliers = 56 (Early Mortal Body → Peak Heavenly Dao).
     */
    public static final int MAX_SUBLEVEL = 56;

    /** Seul royaume dont l'entrée passe par la Tribulation céleste : Tribulation Transcendence. */
    public static final int TIER_TRIBULATION = 10;

    /**
     * Facteur multiplicatif appliqué à la capacité max à chaque montée de sous-niveau (palier).
     * Ex. 1.75 → nouveau max = ancien max × 1.75 ; le Qi actuel est conservé (pas de reset).
     */
    public static final float QI_MAX_GROWTH_FACTOR = 1.75F;

    /**
     * Durée pendant laquelle la barre de Qi reste visible après un changement (en millisecondes).
     */
    public static final long HUD_DISPLAY_DURATION_MS = 5000L;

    /**
     * Durée du fondu d'apparition de la barre de Qi (en millisecondes).
     */
    public static final long HUD_FADE_IN_DURATION_MS = 500L;

    /**
     * Durée du fondu de disparition de la barre de Qi (en millisecondes).
     */
    public static final long HUD_FADE_DURATION_MS = 1000L;

    /**
     * Scale minimum de la barre pendant le fade-in/fade-out (effet plus visible).
     */
    public static final float HUD_FADE_SCALE_MIN = 0.92F;

    /**
     * Vitesse d'animation du remplissage de la barre (0–1) : plus élevé = la barre suit le Qi plus vite.
     */
    public static final float HUD_QI_LERP_SPEED = 0.2F;

    /**
     * Durée d'affichage du texte de montée de niveau au centre de l'écran (en millisecondes).
     */
    public static final long LEVEL_UP_DISPLAY_DURATION_MS = 3000L;

    // -------------------------------------------------------------------------
    // Méditation (touche + immobilité → gain de Qi)
    // -------------------------------------------------------------------------

    /** Durée de méditation pour franchir un palier du premier royaume, en ticks (2 min 30). */
    public static final double MEDITATION_TICKS_PER_PALIER = 3000.0;

    /** Allongement de cette durée à chaque royaume (1.15 = +15 %). */
    public static final double MEDITATION_TIME_GROWTH_PER_TIER = 1.15;

    /** Multiplicateur du gain de Qi dans un biome pur (tag {@code ctdmod:pure_qi}). */
    public static final float PURE_BIOME_MULTIPLIER = 1.5F;

    /** Le même, là où le Qi du ciel est le plus dense (tag {@code ctdmod:dense_qi}). */
    public static final float DENSE_BIOME_MULTIPLIER = 2.5F;

    /** Le même, là où il est corrompu (tag {@code ctdmod:corrupted_qi}), et la toxicité prise à chaque gain. */
    public static final float CORRUPTED_BIOME_MULTIPLIER = 3.0F;
    public static final float CORRUPTED_BIOME_TOXICITY = 1.0F;

    /** Multiplicateur du gain de Qi en méditant près d'une Veine Spirituelle ; se cumule avec le biome pur. */
    public static final float SPIRIT_VEIN_MULTIPLIER = 5.0F;

    /** Distance, en blocs et sur chaque axe, à laquelle une Veine Spirituelle agit. */
    public static final int SPIRIT_VEIN_RANGE = 8;

    /** Durée de méditation que remplace un Cristal d'Esprit, en ticks (30 s). */
    public static final double SPIRIT_CRYSTAL_TICKS = 600.0;

    /** Cristaux d'un rang qu'il faut pour en faire un du rang suivant ; il vaut autant qu'eux. */
    public static final int SPIRIT_CRYSTAL_FUSION = 4;

    /** Délai entre deux Cristaux d'Esprit, en ticks. */
    public static final int SPIRIT_CRYSTAL_COOLDOWN_TICKS = 20;

    /** Nombre de ticks entre deux gains de Qi en méditation (80 = 4 s à 20 TPS). */
    public static final long MEDITATION_INTERVAL_TICKS = 80L;

    /** Vitesse d'interpolation de la barre de Qi pendant la méditation (remplissage plus fluide). */
    public static final float MEDITATION_QI_LERP_SPEED = 0.1F;

    // -------------------------------------------------------------------------
    // Réserve de Qi (dépensée par les techniques, voir ReserveQi)
    // -------------------------------------------------------------------------

    /** Contenance à son ouverture, à Qi Gathering. */
    public static final float RESERVE_BASE = 100F;

    /** Contenance ajoutée par chaque royaume suivant. */
    public static final float RESERVE_PAR_ROYAUME = 25F;

    /** Temps pour la remplir entièrement, en ticks (1 min), et en méditant (12 s). */
    public static final int RESERVE_TICKS_REPOS = 1200;
    public static final int RESERVE_TICKS_MEDITATION = 240;

    /** Pause avant qu'elle se remplisse de nouveau après une dépense, en ticks (5 s) ; méditer la passe. */
    public static final int RESERVE_PAUSE_TICKS = 100;

    /** Intervalle entre deux envois au client pendant le remplissage, en ticks. */
    public static final int RESERVE_SYNC_TICKS = 5;

    // -------------------------------------------------------------------------
    // Animation palier (Early → Mid → Late → Peak)
    // -------------------------------------------------------------------------

    /** Durée totale du pulse de la barre au passage de palier (ms). */
    public static final long PALIER_PULSE_DURATION_MS = 350L;

    /** Scale max de la barre pendant le pulse (ex. 1.12 = +12 %). */
    public static final float PALIER_PULSE_SCALE_MAX = 1.12F;

    /** Alpha max du micro-flash sur la zone de la barre au palier. */
    public static final float PALIER_FLASH_ALPHA_MAX = 0.25F;

    /** Durée du micro-flash palier (ms). */
    public static final long PALIER_FLASH_DURATION_MS = 150L;

    // -------------------------------------------------------------------------
    // Animation tier (Mortal Body V → Body Refining I)
    // -------------------------------------------------------------------------

    /** Durée de l'animation de scale du titre au centre (ms). */
    public static final long TIER_TITLE_SCALE_DURATION_MS = 500L;

    /** Scale initial du titre (apparition). */
    public static final float TIER_TITLE_SCALE_START = 0.4F;

    /** Scale max du titre avant de rester à 1.0. */
    public static final float TIER_TITLE_SCALE_END = 1.2F;

    /** Durée du flash plein écran à la montée de tier (ms). */
    public static final long TIER_SCREEN_FLASH_DURATION_MS = 600L;

    /** Alpha max du flash plein écran (couleur du tier). */
    public static final float TIER_SCREEN_FLASH_ALPHA_MAX = 0.12F;

    private CultivationSettings() {
        // Classe utilitaire : pas d'instanciation.
    }
}

