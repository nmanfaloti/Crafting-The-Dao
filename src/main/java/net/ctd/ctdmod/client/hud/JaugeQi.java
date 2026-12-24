package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.data.CultivationData;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * La jauge de Qi pendant la méditation. Elle respire avec le personnage, des brins de Qi viennent se fondre dans son
 * étoile, chaque gain la parcourt d'une onde, et un palier franchi la remplit d'un coup avant qu'elle ne s'agrandisse.
 */
final class JaugeQi {

    /** Temps pour rattraper le vrai Qi : le gain arrive par à-coups, la jauge avance sans s'arrêter. */
    private static final float RATTRAPAGE_MS = 900;
    private static final float REMPLISSAGE_MS = 110;
    private static final int GAIN_MS = 1200;
    /** Au passage d'un palier : la jauge se remplit, puis éclate. */
    private static final int PLEINE_MS = 450;
    private static final int ECLAT_MS = 1300;
    private static final int BRINS = 12;
    private static final int ETINCELLES = 12;
    private static final int HAUTEUR = 2;
    private static final int OR = 0xFFE3A0;
    private static final int QI = 0xBFE4FF;

    private boolean connue;
    private int palier;
    private float qi;
    /** Ce qui est affiché. */
    private float compte;
    private float progression;
    private long gainMs;
    private long palierMs;

    /** À la prochaine méditation, partir du vrai Qi, sans animation. */
    void oublier() {
        connue = false;
    }

    void suivre(CultivationData data, float ecouleMs) {
        long maintenant = Util.getMillis();
        float reelle = data.maxQi() > 0 ? data.qi() / data.maxQi() : 0;
        if (!connue || data.level() < palier) {
            connue = true;
            compte = data.qi();
            progression = reelle;
            gainMs = maintenant - GAIN_MS;
            palierMs = maintenant - PLEINE_MS - ECLAT_MS;
        } else if (data.level() > palier) {
            palierMs = maintenant;
        } else if (data.qi() > qi) {
            gainMs = maintenant;
        }
        palier = data.level();
        qi = data.qi();

        boolean pleine = maintenant - palierMs < PLEINE_MS;
        progression = approcher(progression, pleine ? 1 : reelle, ecouleMs, pleine ? REMPLISSAGE_MS : RATTRAPAGE_MS);
        compte = approcher(compte, qi, ecouleMs, RATTRAPAGE_MS);
        // Sans cela, un nombre tronqué resterait une unité trop bas.
        if (Math.abs(qi - compte) < .001F * qi) {
            compte = qi;
        }
    }

    private static float approcher(float valeur, float cible, float ecouleMs, float duree) {
        return cible + (valeur - cible) * (float) Math.exp(-ecouleMs / duree);
    }

    float compte() {
        return compte;
    }

    /**
     * Centrée en x = 0.
     *
     * @param ouverture part de la jauge déjà dépliée depuis son milieu
     * @param souffle   respiration du personnage, de -1 (vide) à 1 (plein)
     * @param menace    la prochaine percée attirera la Tribulation
     */
    void dessiner(GuiGraphics graphics, int y, int largeur, float ouverture, float souffle, boolean menace, float alpha) {
        float gauche = -largeur * ouverture / 2;
        float pointe = gauche + largeur * ouverture * progression;
        float milieu = y + HAUTEUR / 2F;
        long maintenant = Util.getMillis();

        brins(graphics, maintenant, largeur / 2F, pointe, milieu, souffle, alpha * ouverture);
        float halo = 24 + 7 * souffle;
        UiSkin.motif(graphics, UiSkin.Motif.GLOW, pointe, milieu, halo, halo,
            teinte(menace ? UiTheme.WARNING : OR, alpha * ouverture * (.5F + .2F * souffle)));

        float gain = Mth.clamp((maintenant - gainMs) / (float) GAIN_MS, 0, 1);
        UiSkin.jauge(graphics, gauche, y, largeur * ouverture, HAUTEUR, progression, 14 + 2 * souffle + 9 * cloche((gain - .5F) * 2), alpha * ouverture);
        if (gain < .75F) {
            float t = gain / .75F;
            float x = Mth.lerp((float) Mth.smoothstep(t), gauche, pointe);
            UiSkin.motif(graphics, UiSkin.Motif.GLOW, x, milieu, 34, 9, teinte(0xFFF6DC, alpha * .9F * cloche(t)));
        }

        float eclat = (maintenant - palierMs - PLEINE_MS) / (float) ECLAT_MS;
        if (eclat > 0 && eclat < 1) {
            eclater(graphics, eclat, milieu, largeur, alpha);
        }
    }

    /** Brins de Qi venus des deux côtés, aspirés par l'étoile ; plus vifs quand le personnage inspire. */
    private static void brins(GuiGraphics graphics, long maintenant, float bord, float pointe, float milieu, float souffle, float alpha) {
        for (int i = 0; i < BRINS; i++) {
            int periode = 3000 + 370 * (i % 4);
            float vie = Mth.frac(maintenant % periode / (float) periode + i * .618034F);
            float cote = i % 2 == 0 ? -1 : 1;
            float depart = cote * (bord + 12 + 34 * Mth.frac(i * .7548777F));
            float ecart = 20 * (Mth.frac(.3F + i * .5698403F) - .5F);
            // Lents au départ, happés à l'arrivée.
            float chute = vie * vie * vie;
            float x = Mth.lerp(chute, depart, pointe);
            float y = milieu + ecart * (1 - chute) + 2 * Mth.sin((vie + i * .37F) * Mth.TWO_PI) * (1 - vie);
            float taille = 6 - 2 * vie;
            UiSkin.motif(graphics, UiSkin.Motif.GLOW, x, y, taille, taille, teinte(QI, alpha * cloche(vie) * (.65F + .25F * souffle)));
        }
    }

    /** Palier franchi : la jauge s'embrase et des étoiles s'en échappent. */
    private static void eclater(GuiGraphics graphics, float t, float milieu, int largeur, float alpha) {
        float reste = (1 - t) * (1 - t);
        float elan = 1 - reste;
        UiSkin.motif(graphics, UiSkin.Motif.GLOW, 0, milieu, largeur * (1 + .35F * elan), 26, teinte(OR, alpha * reste));
        for (int i = 0; i < ETINCELLES; i++) {
            float x = ((i + .5F) / ETINCELLES - .5F) * largeur * (1 + .5F * elan);
            float hauteur = (i % 2 == 0 ? -1 : 1) * (7 + 9 * Mth.frac(i * .618034F)) * elan;
            float cote = 5 + 6 * Mth.frac(i * .7548777F);
            UiSkin.motif(graphics, UiSkin.Motif.STAR, x, milieu + hauteur, cote, cote, teinte(0xFFF4D6, alpha * reste));
        }
    }

    /** 0, 1 puis 0 quand t va de 0 à 1 ; 0 ailleurs. */
    private static float cloche(float t) {
        return t <= 0 || t >= 1 ? 0 : Mth.sin(t * Mth.PI);
    }

    private static int teinte(int rgb, float alpha) {
        return (int) (255 * Mth.clamp(alpha, 0, 1)) << 24 | rgb & 0xFFFFFF;
    }
}
