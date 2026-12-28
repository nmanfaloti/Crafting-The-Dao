package net.ctd.ctdmod.client.cultivation.livre;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.page.PageScreen;
import net.ctd.ctdmod.client.ui.SlantPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Le livre de cultivation ouvert : deux pages de papier, que l'on tourne. Il se rouvre où on l'a laissé. */
public final class LivreScreen extends PageScreen {
    private static final int LARGEUR = 196;
    private static final int HAUTEUR = 240;
    private static final int COUVERTURE = 6;
    private static final int TRANCHE = 4;
    private static final int MARGE = 15;
    /** Sous le texte, pour le numéro de la page. */
    private static final int BAS = 22;
    /** Les flèches des livres du jeu, dans les coins du bas. */
    private static final int FLECHE_LARGE = 23;
    private static final int FLECHE_HAUTE = 13;
    private static final int FLECHE_MARGE = 9;
    private static final int BORD = 4;
    private static final float PLUS_GRAND = 2;
    private static final int DUREE_MS = 320;
    /** La feuille qui tourne passe devant les plantes, les bêtes et les objets dessinés sur les pages du dessous. */
    private static final int FEUILLE = 400;

    private static final int PAPIER_HAUT = 0xFFF1E7CC;
    private static final int PAPIER_BAS = 0xFFE4D5AE;
    private static final int TRANCHE_CLAIRE = 0xFFD9C89C;
    private static final int TRANCHE_SOMBRE = 0xFFAF9A6A;
    private static final int PLI = 0x70402810;
    private static final int RUBAN = 0xFFB02A20;
    private static final int RUBAN_LARGE = 9;
    private static final int RUBAN_HAUT = 12;

    private final Livre livre;
    private final List<Plume.Lien> liens = new ArrayList<>();
    /** Combien de ces liens sont sur la page de gauche. */
    private int liensAGauche;
    private int lienChoisi = -1;
    private int quittee;
    private long tourneeA;

    private LivreScreen(Livre livre) {
        super(livre.titre());
        this.livre = livre;
        quittee = livre.ouverte();
    }

    public static void ouvrir() {
        Minecraft.getInstance().setScreen(new LivreScreen(Livre.CULTIVATION));
    }

    public static void ouvrirHerboriste() {
        Minecraft.getInstance().setScreen(new LivreScreen(Livre.HERBORISTE));
    }

    @Override
    protected void build() {
    }

    private int derniere() {
        return (livre.pages().size() - 1) / 2;
    }

    private static int doublePage(int page) {
        return (page - 1) / 2;
    }

    private static int duJoueur() {
        return doublePage(PagesLivre.page(PagesLivre.royaumeDuJoueur()));
    }

    @Override
    public void removed() {
        super.removed();
        Film.fermer();
    }

    // SA PLACE : le livre garde ses proportions, et prend toute celle de l'écran

    private float echelle() {
        float large = 2 * (LARGEUR + TRANCHE + COUVERTURE + BORD);
        float haute = HAUTEUR + COUVERTURE * 2 + RUBAN_HAUT + BORD * 2;
        return Math.min(PLUS_GRAND, Math.min(width / large, height / haute));
    }

    /** Taille des lettres par rapport au livre : la plus grande, sans dépasser la sienne, qui garde leurs pixels carrés. */
    private float lettres() {
        return UiSkin.echelleNette(echelle()) / echelle();
    }

    private int milieu() {
        return Math.round(width / echelle() / 2);
    }

    private int haut() {
        return Math.round((height / echelle() + RUBAN_HAUT - HAUTEUR) / 2);
    }

    private int gauche(boolean droite) {
        return droite ? milieu() : milieu() - LARGEUR;
    }

    // SON DESSIN

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        float echelle = echelle();
        graphics.pose().pushPose();
        graphics.pose().scale(echelle, echelle, 1);
        livre(graphics);
        fleche(graphics, false, mouseX / echelle, mouseY / echelle);
        fleche(graphics, true, mouseX / echelle, mouseY / echelle);
        graphics.pose().popPose();
    }

    private void livre(GuiGraphics graphics) {
        reliure(graphics);
        liens.clear();
        float temps = (Util.getMillis() - tourneeA) / (float) DUREE_MS;
        if (quittee == livre.ouverte() || temps >= 1) {
            quittee = livre.ouverte();
            page(graphics, livre.ouverte(), false, true);
            liensAGauche = liens.size();
            page(graphics, livre.ouverte(), true, true);
        } else {
            tourner(graphics, Mth.sin(temps * Mth.HALF_PI));
        }
        if (livre.suitLeJoueur()) {
            ruban(graphics);
        }
    }

    /** Le bouton qui tourne la page, là où il en reste une ; il rougit sous la souris. */
    private void fleche(GuiGraphics graphics, boolean droite, double mouseX, double mouseY) {
        if (tourne(droite)) {
            // L'image du jeu est claire comme le papier : l'encre la rend lisible
            int encre = surFleche(droite, mouseX, mouseY) ? Plume.VERMILLON : Plume.ENCRE_PALE;
            graphics.setColor(FastColor.ARGB32.red(encre) / 255f, FastColor.ARGB32.green(encre) / 255f, FastColor.ARGB32.blue(encre) / 255f, 1);
            graphics.blitSprite(ResourceLocation.withDefaultNamespace("widget/page_" + (droite ? "forward" : "backward")),
                flecheX(droite), flecheY(), FLECHE_LARGE, FLECHE_HAUTE);
            graphics.setColor(1, 1, 1, 1);
        }
    }

    private boolean tourne(boolean droite) {
        return droite ? livre.ouverte() < derniere() : livre.ouverte() > 0;
    }

    private int flecheX(boolean droite) {
        return droite ? milieu() + LARGEUR - FLECHE_MARGE - FLECHE_LARGE : milieu() - LARGEUR + FLECHE_MARGE;
    }

    private int flecheY() {
        return haut() + HAUTEUR - FLECHE_MARGE - FLECHE_HAUTE;
    }

    private boolean surFleche(boolean droite, double mouseX, double mouseY) {
        return tourne(droite) && mouseX >= flecheX(droite) && mouseX < flecheX(droite) + FLECHE_LARGE
            && mouseY >= flecheY() && mouseY < flecheY() + FLECHE_HAUTE;
    }

    /** La feuille se lève d'un côté, puis retombe de l'autre avec ce qui est écrit à son dos. */
    private void tourner(GuiGraphics graphics, float temps) {
        boolean avance = livre.ouverte() > quittee;
        page(graphics, avance ? quittee : livre.ouverte(), false, false);
        page(graphics, avance ? livre.ouverte() : quittee, true, false);
        boolean levee = temps < 0.5f;
        float vue = Math.max(0.01f, Math.abs(Mth.cos(temps * Mth.PI)));
        boolean droite = levee == avance;
        graphics.pose().pushPose();
        graphics.pose().translate(milieu(), 0, FEUILLE);
        graphics.pose().scale(vue, 1, 1);
        graphics.pose().translate(-milieu(), 0, 0);
        page(graphics, levee ? quittee : livre.ouverte(), droite, false);
        graphics.fill(gauche(droite), haut(), gauche(droite) + LARGEUR, haut() + HAUTEUR, UiSkin.fade(PLI, 1 - vue));
        graphics.pose().popPose();
    }

    /** La couverture, et la tranche : plus épaisse du côté où il reste le plus de pages. */
    private void reliure(GuiGraphics graphics) {
        int large = LARGEUR + TRANCHE + COUVERTURE;
        int y = haut() - COUVERTURE;
        int hauteur = HAUTEUR + COUVERTURE * 2;
        graphics.fill(milieu() - large, y, milieu() + large, y + hauteur, livre.cuir());
        graphics.renderOutline(milieu() - large, y, large * 2, hauteur, UiTheme.BORDER);
        int lues = 1 + Math.round((TRANCHE - 2f) * livre.ouverte() / derniere());
        for (int i = 0; i < TRANCHE; i++) {
            int couleur = i % 2 == 0 ? TRANCHE_SOMBRE : TRANCHE_CLAIRE;
            if (i < lues) {
                graphics.fill(milieu() - LARGEUR - i - 1, haut() + i, milieu() - LARGEUR - i, haut() + HAUTEUR - i, couleur);
            }
            if (i < TRANCHE - lues) {
                graphics.fill(milieu() + LARGEUR + i, haut() + i, milieu() + LARGEUR + i + 1, haut() + HAUTEUR - i, couleur);
            }
        }
    }

    /** @param suivie vrai si ses liens peuvent être choisis */
    private void page(GuiGraphics graphics, int doublePage, boolean droite, boolean suivie) {
        int x = gauche(droite);
        graphics.fillGradient(x, haut(), x + LARGEUR, haut() + HAUTEUR, PAPIER_HAUT, PAPIER_BAS);
        new SlantPainter(graphics, x, haut(), LARGEUR, HAUTEUR, 0, droite).shine(0.88f, 1, PLI);
        graphics.flush();
        int numero = doublePage * 2 + (droite ? 2 : 1);
        if (numero > livre.pages().size()) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x + MARGE, haut() + MARGE, 0);
        // Les lettres doivent connaître leur vraie taille à l'écran pour rester nettes
        float echelle = echelle();
        graphics.pose().scale(1 / echelle, 1 / echelle, 1);
        UiSkin.avecEchelle(graphics, UiSkin.echelleNette(echelle), () -> {
            float lettres = lettres();
            Plume plume = new Plume(graphics, font, (int) ((LARGEUR - MARGE * 2) / lettres), (int) ((HAUTEUR - MARGE - BAS) / lettres),
                suivie ? liens : new ArrayList<>(), suivie ? lienChoisi : -1);
            livre.pages().get(numero - 1).accept(plume);
            plume.numero(numero);
        });
        graphics.pose().popPose();
    }

    /** Le marque-page dépasse du côté où se trouve le royaume du joueur. */
    private void ruban(GuiGraphics graphics) {
        int x = rubanX();
        int bas = haut() + (duJoueur() == livre.ouverte() ? 6 : -COUVERTURE + 1);
        graphics.fill(x, haut() - COUVERTURE - RUBAN_HAUT, x + RUBAN_LARGE, bas, RUBAN);
        graphics.fill(x + 1, haut() - COUVERTURE - RUBAN_HAUT, x + 2, bas, UiSkin.fade(0xFFFFFFFF, 0.25f));
    }

    private int rubanX() {
        boolean droite = duJoueur() == livre.ouverte() ? PagesLivre.page(PagesLivre.royaumeDuJoueur()) % 2 == 0 : duJoueur() > livre.ouverte();
        return milieu() + (droite ? 1 : -1) * LARGEUR * 3 / 4 - RUBAN_LARGE / 2;
    }

    // CE QUE FAIT LE JOUEUR

    private void aller(int doublePage) {
        int ouverte = livre.ouverte();
        int voulue = Math.clamp(doublePage, 0, derniere());
        if (voulue != ouverte) {
            quittee = ouverte;
            livre.ouvrirA(voulue);
            tourneeA = Util.getMillis();
            lienChoisi = -1;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
        }
    }

    @Override
    public boolean keyPressed(int touche, int scanCode, int modifiers) {
        switch (touche) {
            case InputConstants.KEY_LEFT, InputConstants.KEY_PAGEUP -> aller(livre.ouverte() - 1);
            case InputConstants.KEY_RIGHT, InputConstants.KEY_PAGEDOWN -> aller(livre.ouverte() + 1);
            case InputConstants.KEY_HOME -> aller(0);
            case InputConstants.KEY_END -> aller(livre.suitLeJoueur() ? duJoueur() : derniere());
            case InputConstants.KEY_UP -> choisir(-1);
            case InputConstants.KEY_DOWN -> choisir(1);
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> {
                if (lienChoisi >= 0 && lienChoisi < liens.size()) {
                    aller(doublePage(liens.get(lienChoisi).page()));
                }
            }
            default -> {
                return super.keyPressed(touche, scanCode, modifiers);
            }
        }
        return true;
    }

    private void choisir(int pas) {
        if (!liens.isEmpty()) {
            lienChoisi = lienChoisi < 0 ? pas > 0 ? 0 : liens.size() - 1 : Math.floorMod(lienChoisi + pas, liens.size());
        }
    }

    /** Une flèche, un lien ou le marque-page. */
    @Override
    public boolean mouseClicked(double sourisX, double sourisY, int button) {
        double mouseX = sourisX / echelle();
        double mouseY = sourisY / echelle();
        if (livre.suitLeJoueur() && mouseX >= rubanX() && mouseX < rubanX() + RUBAN_LARGE && mouseY < haut() && mouseY >= haut() - COUVERTURE - RUBAN_HAUT) {
            aller(duJoueur());
            return true;
        }
        for (boolean cote : new boolean[] {false, true}) {
            if (surFleche(cote, mouseX, mouseY)) {
                aller(livre.ouverte() + (cote ? 1 : -1));
                return true;
            }
        }
        if (Math.abs(mouseX - milieu()) > LARGEUR || mouseY < haut() || mouseY > haut() + HAUTEUR) {
            return super.mouseClicked(sourisX, sourisY, button);
        }
        boolean droite = mouseX >= milieu();
        double hauteur = (mouseY - haut() - MARGE) / lettres();
        for (Plume.Lien lien : droite ? liens.subList(liensAGauche, liens.size()) : liens.subList(0, Math.min(liensAGauche, liens.size()))) {
            if (hauteur >= lien.haut() && hauteur < lien.bas()) {
                aller(doublePage(lien.page()));
                return true;
            }
        }
        return super.mouseClicked(sourisX, sourisY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        aller(livre.ouverte() - (int) Math.signum(scrollY));
        return true;
    }
}
