package net.ctd.ctdmod.client;

/**
 * État client lisible par le HUD (ex. barre de Qi).
 * Mis à jour quand le serveur annonce la méditation du joueur ; ne contient pas de référence
 * à des classes client-only pour rester chargeable côté serveur.
 */
public final class CTDClientState {

    private static volatile boolean meditating;

    private CTDClientState() {
    }

    public static void setMeditating(boolean value) {
        meditating = value;
    }

    public static boolean isMeditating() {
        return meditating;
    }

    private static volatile float toxicity;
    private static volatile boolean qiDeviated;

    /** Toxicité du joueur local (0-100) et Déviation du Qi, envoyées par le serveur. */
    public static void setToxicity(float value, boolean deviated) {
        toxicity = value;
        qiDeviated = deviated;
    }

    public static float toxicity() {
        return toxicity;
    }

    public static boolean isQiDeviated() {
        return qiDeviated;
    }
}
