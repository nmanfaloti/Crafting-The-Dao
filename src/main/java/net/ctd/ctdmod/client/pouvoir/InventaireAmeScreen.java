package net.ctd.ctdmod.client.pouvoir;

import net.ctd.ctdmod.client.ui.CTDContainerScreen;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.menu.InventaireAmeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** L'inventaire de l'âme, sous le ciel étoilé de la cultivation. */
public class InventaireAmeScreen extends CTDContainerScreen<InventaireAmeMenu> {
    private static final int LARGEUR = 176;
    private static final int HAUTEUR = 178;
    private static final int TITRE_Y = 8;

    public InventaireAmeScreen(InventaireAmeMenu menu, Inventory inventaire, Component titre) {
        super(menu, inventaire, titre, LARGEUR, HAUTEUR);
    }

    @Override
    protected void build() {
        // Rien de plus que les cases.
    }

    @Override
    protected void drawPanels(GuiGraphics graphics) {
        UiSkin.voilePanneau(graphics, UiSkin.Fond.CIEL, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component nom = UiSkin.titre(title);
        graphics.drawString(font, nom, (imageWidth - font.width(nom)) / 2, TITRE_Y, UiTheme.TEXT_TITLE, true);
    }
}
