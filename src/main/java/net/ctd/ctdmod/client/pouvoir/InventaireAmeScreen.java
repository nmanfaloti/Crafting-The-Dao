package net.ctd.ctdmod.client.pouvoir;

import net.ctd.ctdmod.client.page.ModPage;
import net.ctd.ctdmod.client.page.PageNav;
import net.ctd.ctdmod.client.ui.CTDContainerScreen;
import net.ctd.ctdmod.menu.InventaireAmeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** L'inventaire de l'âme : une page comme les autres, avec des cases. */
public class InventaireAmeScreen extends CTDContainerScreen<InventaireAmeMenu> {
    private static final int LARGEUR = 176;
    private static final int HAUTEUR = 178;

    private final PageNav nav = new PageNav(ModPage.SOUL);

    public InventaireAmeScreen(InventaireAmeMenu menu, Inventory inventaire, Component titre) {
        super(menu, inventaire, titre, LARGEUR, HAUTEUR);
    }

    @Override
    protected void build() {
        topPos = PageNav.ROOM + (height - PageNav.ROOM - imageHeight) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        nav.render(graphics, font, width, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return nav.mouseClicked(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return nav.keyPressed(this, keyCode, scanCode) || super.keyPressed(keyCode, scanCode, modifiers);
    }
}
