package net.ctd.ctdmod.client.page;

import net.ctd.ctdmod.client.ui.CTDMenuScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Base of the screens of a menu without slots that are a page: no frame, the night over the world. */
public abstract class PageMenuScreen<M extends AbstractContainerMenu> extends CTDMenuScreen<M> {
    protected PageMenuScreen(M menu, Component title) {
        super(menu, title);
    }

    protected int pageWidth(int most) {
        return Math.min(width - Page.MARGIN * 2, most);
    }

    protected int pageHeight(int most) {
        return Math.min(height - Page.MARGIN * 2, most);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Page.night(graphics, width, height);
    }
}
