package net.ctd.ctdmod.client.page;

import net.ctd.ctdmod.client.ui.CTDScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Base of the screens without a menu that are a page: no frame, the night over the world, which goes on behind. */
public abstract class PageScreen extends CTDScreen {
    protected PageScreen(Component title) {
        super(title);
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

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
