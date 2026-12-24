package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Place des yeux sur le visage d'un skin, qui varie d'un skin personnalisé à l'autre.
 *
 * @param ligne   première ligne de l'œil sur les huit du visage, 0 en haut
 * @param colonne première des deux colonnes de l'œil, depuis chaque bord du visage
 * @param hauteur une ou deux lignes
 */
record Yeux(int ligne, int colonne, int hauteur) {

    /** Skins de Minecraft, et repli quand aucun œil n'est reconnu. */
    static final Yeux DEFAUT = new Yeux(4, 1, 1);

    private static final float SCORE_MIN = 1.45F;

    private static final Map<ResourceLocation, Yeux> CONNUS = new HashMap<>();

    /** Yeux du skin, lus une seule fois. À appeler sur le fil de rendu. */
    static Yeux de(ResourceLocation skin) {
        return CONNUS.computeIfAbsent(skin, Yeux::lire);
    }

    /** Relit le skin sur la carte graphique : Minecraft n'en garde pas de copie. */
    private static Yeux lire(ResourceLocation skin) {
        Minecraft.getInstance().getTextureManager().getTexture(skin).bind();
        int largeur = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int hauteur = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (largeur < 64 || hauteur < 32) {
            return DEFAUT;
        }
        try (NativeImage image = new NativeImage(largeur, hauteur, false)) {
            image.downloadTexture(0, false);
            int pas = largeur / 64;
            return chercher((x, y) -> argb(image.getPixelRGBA(x * pas, y * pas)));
        }
    }

    /** NativeImage range ses composantes dans l'ordre alpha, bleu, vert, rouge. */
    private static int argb(int abgr) {
        return abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF;
    }

    /**
     * Cherche deux petits blocs symétriques qui tranchent sur la peau, avec un blanc et un iris.
     *
     * @param pixel couleur ARGB d'un pixel d'un skin de 64 pixels de large
     */
    static Yeux chercher(IntBinaryOperator pixel) {
        int[][] visage = new int[8][8];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int dessus = pixel.applyAsInt(40 + x, 8 + y);
                visage[y][x] = dessus >>> 24 > 127 ? dessus : pixel.applyAsInt(8 + x, 8 + y);
            }
        }
        int peau = peau(visage);
        Yeux meilleur = DEFAUT;
        float record = SCORE_MIN;
        for (int hauteur = 1; hauteur <= 2; hauteur++) {
            for (int ligne = 2; ligne + hauteur <= 7; ligne++) {
                for (int colonne = 0; colonne <= 2; colonne++) {
                    float droit = score(visage, peau, ligne, hauteur, colonne, colonne + 1);
                    float gauche = score(visage, peau, ligne, hauteur, 7 - colonne, 6 - colonne);
                    // Une mèche peut cacher un œil : le meilleur des deux compte un peu.
                    float score = .7F * Math.min(droit, gauche) + .3F * Math.max(droit, gauche) + (colonne == 1 ? .25F : 0);
                    if (score > record) {
                        record = score;
                        meilleur = new Yeux(ligne, colonne, hauteur);
                    }
                }
            }
        }
        return meilleur;
    }

    /** Couleur médiane du bas du visage. */
    private static int peau(int[][] visage) {
        int couleur = 0;
        for (int decalage = 0; decalage <= 16; decalage += 8) {
            int[] valeurs = new int[24];
            for (int i = 0; i < valeurs.length; i++) {
                valeurs[i] = visage[4 + i / 6][1 + i % 6] >> decalage & 255;
            }
            Arrays.sort(valeurs);
            couleur |= valeurs[valeurs.length / 2] << decalage;
        }
        return couleur;
    }

    private static float score(int[][] visage, int peau, int ligne, int hauteur, int a, int b) {
        float different = 0;
        float blanc = 0;
        float iris = 0;
        for (int y = ligne; y < ligne + hauteur; y++) {
            int[] l = visage[y];
            different += (tranche(l[a], peau) + tranche(l[b], peau)) / (2 * hauteur);
            blanc = Math.max(blanc, Math.max(blancheur(l[a]), blancheur(l[b])));
            iris = Math.max(iris, ecart(l[a], l[b]));
        }
        int bas = ligne + hauteur - 1;
        float bords = (tranche(visage[ligne][a], visage[ligne - 1][a]) + tranche(visage[ligne][b], visage[ligne - 1][b])
            + tranche(visage[bas][a], visage[bas + 1][a]) + tranche(visage[bas][b], visage[bas + 1][b])) / 4;
        return .6F * different + .3F * blanc + .6F * iris + .5F * bords;
    }

    /** 0 pour la même couleur, 1 dès que la différence saute aux yeux. */
    private static float tranche(int c, int d) {
        return Math.min(1, 3 * ecart(c, d));
    }

    /** 1 pour un blanc pur, 0 pour une couleur vive ou sombre. */
    private static float blancheur(int c) {
        return Math.min(c >> 16 & 255, Math.min(c >> 8 & 255, c & 255)) / 255F;
    }

    /** Écart moyen des trois composantes, de 0 à 1. */
    private static float ecart(int c, int d) {
        return (Math.abs((c >> 16 & 255) - (d >> 16 & 255)) + Math.abs((c >> 8 & 255) - (d >> 8 & 255)) + Math.abs((c & 255) - (d & 255))) / 765F;
    }
}
