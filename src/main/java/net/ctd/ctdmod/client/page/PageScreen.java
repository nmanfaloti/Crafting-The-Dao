package net.ctd.ctdmod.client.page;

import com.mojang.blaze3d.platform.InputConstants;
import javax.annotation.Nullable;
import net.ctd.ctdmod.client.ui.CTDScreen;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiRoots;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Base of the screens without a menu that are a page: no frame, the night over the world, which goes on behind. One of
 * the {@link ModPage}s has their names at its top, and the keys that lead from one to another.
 */
public abstract class PageScreen extends CTDScreen {
    @Nullable
    private final PageNav nav;

    /** A page of its own, which the others do not lead to. */
    protected PageScreen(Component title) {
        super(title);
        nav = null;
    }

    protected PageScreen(Component title, ModPage page) {
        super(title);
        nav = new PageNav(page);
    }

    /** Room taken at the top by the names of the pages. */
    protected int navRoom() {
        return nav == null ? 0 : PageNav.ROOM;
    }

    protected int pageWidth(int most) {
        return Math.min(width - Page.MARGIN * 2, most);
    }

    protected int pageHeight(int most) {
        return Math.min(height - navRoom() - Page.MARGIN * 2, most);
    }

    /** Puts the whole page in the middle of the room it has. */
    protected <T extends UiElement> T addPage(T element) {
        return add(element, (UiRoots.Placement) (page, screenWidth, screenHeight) -> page.setPosition(
                (screenWidth - page.width()) / 2, navRoom() + (screenHeight - navRoom() - page.height()) / 2));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Page.night(graphics, width, height);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (nav != null) {
            nav.render(graphics, font, width, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return nav != null && nav.mouseClicked(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean writes = getFocused() instanceof EditBox box && box.isFocused();
        if (!writes && nav != null && nav.keyPressed(this, keyCode, scanCode)) {
            return true;
        }
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (!writes && minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode))) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
