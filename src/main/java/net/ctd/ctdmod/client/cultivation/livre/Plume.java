package net.ctd.ctdmod.client.cultivation.livre;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.hud.Signs;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.herb.HerbStage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Écrit à l'encre sur une page du livre, de haut en bas. Le papier est clair : ni ombre ni lettres fines. */
final class Plume {
    /** Largeur gardée pour le nom d'une rangée. */
    private static final int NOM = 60;
    static final int ENCRE = 0xFF24160C;
    static final int ENCRE_PALE = 0xFF5E472E;
    static final int VERMILLON = 0xFF9A2318;
    private static final int NUIT = 0xFF0B1024;
    private static final int TRAIT = 0x80805A2C;
    private static final int LIGNE = 11;
    private static final int LIGNE_TITRE = 14;
    private static final int RETRAIT = 7;
    /** Devant la page, comme les objets des inventaires. */
    private static final int PROFONDEUR = 150;
    private static final int IMAGE = 16;
    /** Combien de fois sa taille d'inventaire fait un objet du livre. */
    private static final int OBJET = 2;
    private static final String[] FLAMME = {"...r...", "..rr...", "..rrr..", ".rrorr.", ".roorr.", ".rooor.", "..rrr.."};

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
        y += cote + 1;
    }

    /** Une herbe en terre, en volume comme dans le monde, sur un trait de sol. */
    void plante(HerbBlock herbe, HerbStage stade, int cote) {
        PoseStack place = graphics.pose();
        place.pushPose();
        place.translate(largeur / 2f, y + cote, PROFONDEUR);
        place.scale(cote, -cote, cote);
        place.mulPose(Axis.XP.rotationDegrees(15));
        place.mulPose(Axis.YP.rotationDegrees(30));
        place.translate(-0.5f, 0, -0.5f);
        Lighting.setupFor3DItems();
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(herbe.aged(stade.years()), place, graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        graphics.flush();
        place.popPose();
        y += cote + 1;
        graphics.fill((largeur - cote) / 2 - 8, y, (largeur + cote) / 2 + 8, y + 2, ENCRE_PALE);
        y += 4;
    }

    /** Dessine une créature, du milieu de ses pieds, en blocs. */
    interface Peintre {
        void peindre(PoseStack pose, MultiBufferSource buffers, int lumiere, int teinte);
    }

    /** Une créature de trois quarts, sur un trait de sol. @param blocs dans la largeur de la page @param hauts la hauteur, en blocs */
    void creature(float blocs, float hauts, Peintre peintre) {
        float bloc = largeur / blocs;
        int haut = Math.round(bloc * hauts);
        PoseStack place = graphics.pose();
        place.pushPose();
        place.translate(largeur / 2f, y + haut - 4, PROFONDEUR);
        place.scale(bloc, -bloc, bloc);
        place.mulPose(Axis.XP.rotationDegrees(12));
        place.mulPose(Axis.YP.rotationDegrees(-55));
        Lighting.setupForEntityInInventory();
        peintre.peindre(place, graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        graphics.flush();
        Lighting.setupFor3DItems();
        place.popPose();
        y += haut + 4;
        graphics.fill(largeur / 8, y, largeur * 7 / 8, y + 2, ENCRE_PALE);
        y += 8;
    }

    /** Un objet du jeu, son nom à côté et une note dessous. */
    void objet(ItemStack objet, Component note) {
        int haut = y;
        graphics.pose().pushPose();
        graphics.pose().translate(0, y, 0);
        graphics.pose().scale(OBJET, OBJET, 1);
        graphics.renderItem(objet, 0, 0);
        graphics.pose().popPose();
        ecrire(UiSkin.texte(objet.getHoverName()), IMAGE * OBJET + 5, ENCRE);
        ecrire(UiSkin.texte(note), IMAGE * OBJET + 5, ENCRE_PALE);
        y = Math.max(y, haut + IMAGE * OBJET) + 5;
    }

    /** L'ombre d'un objet que le joueur ne connaît pas encore. */
    void ombre(ItemStack objet, Component note) {
        int haut = y;
        graphics.flush();
        RenderSystem.setShaderColor(0.16f, 0.11f, 0.07f, 1);
        graphics.pose().pushPose();
        graphics.pose().translate(0, y, 0);
        graphics.pose().scale(OBJET, OBJET, 1);
        graphics.renderItem(objet, 0, 0);
        graphics.pose().popPose();
        graphics.flush();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        y += LIGNE;
        ecrire(UiSkin.texte(note), IMAGE * OBJET + 5, ENCRE_PALE);
        y = Math.max(y, haut + IMAGE * OBJET) + 6;
    }

    /** Une petite flamme par force du feu, à droite. */
    private void flammes(int combien, int haut) {
        for (int i = 0; i < combien; i++) {
            int x = largeur - 8 * (combien - i);
            for (int rang = 0; rang < FLAMME.length; rang++) {
                for (int col = 0; col < FLAMME[rang].length(); col++) {
                    char point = FLAMME[rang].charAt(col);
                    if (point != '.') {
                        graphics.fill(x + col, haut + rang, x + col + 1, haut + rang + 1, point == 'r' ? VERMILLON : 0xFFE8902A);
                    }
                }
            }
        }
    }

    /** Un objet, son nom, et dessous ce qu'il faut pour le faire. @param feu la force du feu qu'il aime, de 1 à 3 */
    void recette(ItemStack objet, List<ItemStack> parts, int feu) {
        int haut = y;
        int gauche = Math.round(IMAGE * OBJET) + 5;
        graphics.pose().pushPose();
        graphics.pose().translate(0, y, 0);
        graphics.pose().scale(OBJET, OBJET, 1);
        graphics.renderItem(objet, 0, 0);
        graphics.pose().popPose();
        ecrire(UiSkin.texte(objet.getHoverName()), gauche, ENCRE);
        for (int i = 0; i < parts.size(); i++) {
            graphics.renderItem(parts.get(i), gauche + i * (IMAGE + 2), y);
        }
        flammes(feu, y + 5);
        y = Math.max(y + IMAGE, haut + Math.round(IMAGE * OBJET)) + 6;
    }

    /** Des objets côte à côte, sans leur nom. */
    void rangee(List<ItemStack> objets) {
        rangee(objets, 0);
        y += IMAGE * OBJET + 8;
    }

    /** La même, après un nom écrit sur la même ligne. */
    void rangee(Component nom, List<ItemStack> objets) {
        graphics.drawString(font, UiSkin.texte(nom), 0, y + (IMAGE * OBJET - font.lineHeight) / 2, ENCRE, false);
        rangee(objets, NOM);
        y += IMAGE * OBJET + 4;
    }

    private void rangee(List<ItemStack> objets, int gauche) {
        for (int i = 0; i < objets.size(); i++) {
            graphics.pose().pushPose();
            graphics.pose().translate(gauche + i * (IMAGE * OBJET + 6), y, 0);
            graphics.pose().scale(OBJET, OBJET, 1);
            graphics.renderItem(objets.get(i), 0, 0);
            graphics.pose().popPose();
        }
    }

    /** Le titre d'une page et son trait. */
    void titre(Component texte) {
        centrer(UiSkin.grandTitre(texte), LIGNE_TITRE, VERMILLON);
        trait();
    }

    void sousTitre(Component texte) {
        ecrire(UiSkin.texte(texte), 0, VERMILLON);
        y += 1;
    }

    void sousTitreCentre(Component texte) {
        centrer(UiSkin.texte(texte), LIGNE, VERMILLON);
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
        graphics.drawString(font, UiSkin.texte(Component.literal(Integer.toString(valeur))), 6, y, encre, false);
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
