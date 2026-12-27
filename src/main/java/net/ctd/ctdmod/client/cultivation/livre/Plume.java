package net.ctd.ctdmod.client.cultivation.livre;

import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.hud.Signs;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/** Écrit à l'encre sur une page du livre, de haut en bas. Le papier est clair : ni ombre ni lettres fines. */
final class Plume {
    static final int ENCRE = 0xFF24160C;
    static final int ENCRE_PALE = 0xFF5E472E;
    static final int VERMILLON = 0xFF9A2318;
    private static final int NUIT = 0xFF0B1024;
    private static final int TRAIT = 0x80805A2C;
    private static final int LIGNE = 11;
    private static final int LIGNE_TITRE = 14;
    private static final int RETRAIT = 7;

    private final GuiGraphics graphics;
    private final Font font;
    private final int largeur;
    private final int hauteur;
    /** Reçoit la place des liens, sinon nul. */
    private final List<Lien> liens;
    private final int lienChoisi;
    private int y;

    /** Une ligne qui mène à une page, et sa hauteur sur celle où elle est écrite. */
    record Lien(int page, int haut, int bas) {
    }

    /** @param lienChoisi le rang, parmi tous les liens déjà posés, de celui que le clavier a choisi */
    Plume(GuiGraphics graphics, Font font, int largeur, int hauteur, List<Lien> liens, int lienChoisi) {
        this.graphics = graphics;
        this.font = font;
        this.largeur = largeur;
        this.hauteur = hauteur;
        this.liens = liens;
        this.lienChoisi = lienChoisi;
    }

    /** Ce qui reste sous la dernière ligne. */
    int reste() {
        return hauteur - y;
    }

    void espace(int pixels) {
        y += pixels;
    }

    void signe(String nom, int cote, int couleur) {
        Signs.draw(graphics, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/gui/cultivation/sign/" + nom + ".png"), largeur / 2f, y + cote / 2f, cote, couleur);
        y += cote + 4;
    }

    /** Le titre d'une page et son trait. */
    void titre(Component texte) {
        centrer(UiSkin.grandTitre(texte), LIGNE_TITRE, VERMILLON);
        trait();
    }

    void sousTitre(Component texte) {
        ecrire(UiSkin.titre(texte), 0, VERMILLON);
        y += 1;
    }

    void texte(Component texte) {
        ecrire(UiSkin.texte(texte), 0, ENCRE);
        y += 4;
    }

    void note(Component texte) {
        ecrire(UiSkin.texte(texte), 0, ENCRE_PALE);
        y += 4;
    }

    void noteCentree(Component texte) {
        centrer(UiSkin.texte(texte), LIGNE, ENCRE_PALE);
    }

    void point(Component texte) {
        graphics.fill(1, y + 4, 4, y + 7, VERMILLON);
        ecrire(UiSkin.texte(texte), RETRAIT, ENCRE);
        y += 3;
    }

    /** Un film dans son cadre, sur toute la largeur. */
    void film(Film film) {
        int haut = Math.round(largeur * Film.FORME);
        graphics.fill(-2, y - 2, largeur + 2, y + haut + 2, ENCRE_PALE);
        graphics.fill(-1, y - 1, largeur + 1, y + haut + 1, NUIT);
        film.dessiner(graphics, 0, y, largeur, haut);
        y += haut + 8;
    }

    /** Une mesure qui se remplit, son nom dessus et ce qu'elle vaut à droite. */
    void mesure(Component nom, Component valeur, float part) {
        graphics.drawString(font, UiSkin.texte(nom), 0, y, ENCRE, false);
        Component droite = UiSkin.texte(valeur);
        graphics.drawString(font, droite, largeur - font.width(droite), y, ENCRE_PALE, false);
        y += LIGNE + 1;
        jauge(part);
        y += 5;
    }

    /** Un seuil sous une mesure : une ligne à sa hauteur, son nom, à l'encre vive une fois passé. */
    void seuil(int valeur, Component effet, boolean passe) {
        int encre = passe ? VERMILLON : ENCRE_PALE;
        graphics.fill(0, y + 1, 2, y + 9, encre);
        graphics.drawString(font, UiSkin.nombreMoyen(Component.literal(Integer.toString(valeur))), 6, y, encre, false);
        graphics.drawString(font, UiSkin.texte(effet), 30, y, encre, false);
        y += LIGNE + 6;
    }

    void trait() {
        graphics.fill(0, y, largeur, y + 1, TRAIT);
        y += 6;
    }

    /** Ce qui est rempli d'une mesure, de 0 à 1. */
    void jauge(float part) {
        graphics.fill(0, y, largeur, y + 4, TRAIT);
        graphics.fill(0, y, Math.round(largeur * Math.clamp(part, 0, 1)), y + 4, VERMILLON);
        y += 9;
    }

    /** @param pas hauteur de la ligne */
    void lien(Component texte, int page, int pas, int couleur) {
        boolean choisi = liens.size() == lienChoisi;
        int encre = choisi ? VERMILLON : couleur;
        if (choisi) {
            graphics.fill(-3, y - 1, largeur + 3, y + pas - 1, 0x30805A2C);
        }
        FormattedCharSequence numero = UiSkin.texte(Component.literal(Integer.toString(page))).getVisualOrderText();
        graphics.drawString(font, UiSkin.texte(texte), 0, y, encre, false);
        graphics.drawString(font, numero, largeur - font.width(numero), y, encre, false);
        liens.add(new Lien(page, y - 1, y + pas - 1));
        y += pas;
    }

    void numero(int page) {
        FormattedCharSequence texte = UiSkin.texte(Component.literal(Integer.toString(page))).getVisualOrderText();
        graphics.drawString(font, texte, (largeur - font.width(texte)) / 2, hauteur + 3, ENCRE_PALE, false);
    }

    private void ecrire(Component texte, int retrait, int couleur) {
        for (FormattedCharSequence ligne : font.split(texte, largeur - retrait)) {
            graphics.drawString(font, ligne, retrait, y, couleur, false);
            y += LIGNE;
        }
    }

    private void centrer(Component texte, int pas, int couleur) {
        for (FormattedCharSequence ligne : font.split(texte, largeur)) {
            graphics.drawString(font, ligne, (largeur - font.width(ligne)) / 2, y, couleur, false);
            y += pas;
        }
    }
}
