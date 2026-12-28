package net.ctd.ctdmod.client.page;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * La barre en haut de toutes les pages du mod : leurs noms et leurs touches. On passe de l'une à l'autre avec la touche
 * de chacune, avec Tab (Maj + Tab en arrière), ou à la souris. La touche de la page ouverte la ferme.
 */
public final class PageNav {
    /** Place prise en haut de l'écran. */
    public static final int ROOM = 22;
    private static final int TEXTE_Y = 7;
    private static final int LIGNE_Y = 18;
    private static final int ECART = 18;
    private static final int ECART_SERRE = 8;
    private static final int ECART_TOUCHE = 4;
    private static final int EPAISSEUR_OUVERTE = 2;

    /** @param touche ce qu'on écrit après le nom, vide s'il n'y a pas la place */
    private record Nom(ModPage page, Component texte, Component touche, int x, int largeur) {
    }

    private final ModPage ouverte;
    private List<Nom> noms = List.of();

    public PageNav(ModPage ouverte) {
        this.ouverte = ouverte;
    }

    // DESSIN

    public void render(GuiGraphics graphics, Font font, int largeurEcran, int mouseX, int mouseY) {
        noms = placer(font, largeurEcran);
        graphics.fill(0, LIGNE_Y, largeurEcran, LIGNE_Y + 1, UiTheme.PANEL_BORDER);
        for (Nom nom : noms) {
            boolean ici = nom.page == ouverte;
            boolean survol = estSur(nom, mouseX, mouseY);
            graphics.drawString(font, nom.texte, nom.x, TEXTE_Y, ici ? UiTheme.TEXT_TITLE : survol ? UiTheme.TEXT : UiTheme.TEXT_HINT, true);
            graphics.drawString(font, nom.touche, nom.x + nom.largeur - font.width(nom.touche), TEXTE_Y, ici ? UiTheme.TEXT : Page.OFF, true);
            if (ici || survol) {
                graphics.fill(nom.x, LIGNE_Y + 1 - (ici ? EPAISSEUR_OUVERTE : 1), nom.x + nom.largeur, LIGNE_Y + 1, UiTheme.BORDER);
            }
        }
    }

    /** Au milieu de l'écran. S'il est trop étroit : plus serrés, puis sans leurs touches. */
    private List<Nom> placer(Font font, int largeurEcran) {
        List<ModPage> pages = ModPage.pour(Minecraft.getInstance().player, ouverte);
        List<Nom> places = placer(font, largeurEcran, pages, ECART, true);
        if (places.getFirst().x < Page.MARGIN) {
            places = placer(font, largeurEcran, pages, ECART_SERRE, true);
        }
        return places.getFirst().x < 0 ? placer(font, largeurEcran, pages, ECART_SERRE, false) : places;
    }

    private static List<Nom> placer(Font font, int largeurEcran, List<ModPage> pages, int ecart, boolean avecTouches) {
        List<Nom> sansPlace = pages.stream().map(page -> {
            Component texte = UiSkin.texte(page.nom());
            Component touche = avecTouches ? page.touche().filter(une -> !une.isUnbound())
                .map(une -> Page.small(une.getTranslatedKeyMessage())).orElse(Component.empty()) : Component.empty();
            int largeurTouche = font.width(touche);
            return new Nom(page, texte, touche, 0, font.width(texte) + (largeurTouche == 0 ? 0 : ECART_TOUCHE + largeurTouche));
        }).toList();
        int x = (largeurEcran - sansPlace.stream().mapToInt(Nom::largeur).sum() - ecart * (pages.size() - 1)) / 2;
        List<Nom> places = new ArrayList<>();
        for (Nom nom : sansPlace) {
            places.add(new Nom(nom.page, nom.texte, nom.touche, x, nom.largeur));
            x += nom.largeur + ecart;
        }
        return places;
    }

    private static boolean estSur(Nom nom, double x, double y) {
        return y >= 0 && y < ROOM && x >= nom.x - ECART_TOUCHE && x < nom.x + nom.largeur + ECART_TOUCHE;
    }

    // CE QUE FAIT LE JOUEUR

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Optional<Nom> clique = noms.stream().filter(nom -> estSur(nom, mouseX, mouseY)).findFirst();
        if (button != InputConstants.MOUSE_BUTTON_LEFT || clique.isEmpty()) {
            return false;
        }
        aller(clique.get().page);
        return true;
    }

    /** À appeler quand rien ne s'écrit : les lettres sont des touches. */
    public boolean keyPressed(Screen ecran, int keyCode, int scanCode) {
        List<ModPage> pages = ModPage.pour(Minecraft.getInstance().player, ouverte);
        if (keyCode == InputConstants.KEY_TAB) {
            aller(pages.get(Math.floorMod(pages.indexOf(ouverte) + (Screen.hasShiftDown() ? -1 : 1), pages.size())));
            return true;
        }
        for (ModPage page : pages) {
            Optional<KeyMapping> touche = page.touche();
            if (touche.isPresent() && touche.get().matches(keyCode, scanCode)) {
                if (page == ouverte) {
                    ecran.onClose();
                } else {
                    aller(page);
                }
                return true;
            }
        }
        return false;
    }

    private void aller(ModPage page) {
        if (page != ouverte) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            page.ouvrir();
        }
    }
}
