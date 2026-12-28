package net.ctd.ctdmod.client.ui;

import net.ctd.ctdmod.client.page.Page;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * Base of the mod's inventory screens (the client side of a {@code CTDMenu}).
 * <p>
 * It draws the night of the pages and a frame under every slot of the menu in the mod's {@link UiTheme},
 * with no texture to make. Extra elements (gauges, buttons, texts) are added in {@link #build()} with
 * {@link #addInPanel}, at a position relative to the top-left corner of the panel, or anywhere on
 * the screen with {@link #add}. Vanilla slot behaviour (drag, shift-click, tooltips) is unchanged.
 * <p>
 * Link the screen to its menu type in {@code RegisterMenuScreensEvent}.
 */
public abstract class CTDContainerScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    private static final int TITLE_X = 8;
    private static final int TITLE_Y = 5;
    /** Of the line under the title. The slots start under it. */
    private static final int RULE_Y = 19;

    private final UiRoots ui = new UiRoots();

    protected CTDContainerScreen(M menu, Inventory playerInventory, Component title, int panelWidth, int panelHeight) {
        super(menu, playerInventory, title);
        this.imageWidth = panelWidth;
        this.imageHeight = panelHeight;
        this.inventoryLabelY = panelHeight - 94;
    }

    /** Creates the extra elements of the screen. Called on open and on every resize. */
    protected abstract void build();

    /** Adds an element at a position relative to the top-left corner of the panel. */
    protected <T extends UiElement> T addInPanel(T element, int x, int y) {
        return ui.add(element, UiRoots.Placement.at(() -> leftPos + x, () -> topPos + y));
    }

    /** Adds an element anywhere on the screen. */
    protected <T extends UiElement> T add(T element, UiRoots.Placement placement) {
        return ui.add(element, placement);
    }

    @Override
    protected void init() {
        super.init();
        ui.clear();
        build();
    }

    // DRAWING

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawPanels(graphics);
        for (Slot slot : menu.slots) {
            UiTheme.drawSlot(graphics, leftPos + slot.x - 1, topPos + slot.y - 1);
        }
    }

    /** The night of the pages, in place of the dark veil of the screens with an inventory. */
    @Override
    public void renderTransparentBackground(GuiGraphics graphics) {
        renderBlurredBackground(minecraft.getTimer().getGameTimeDeltaPartialTick(false));
        Page.night(graphics, width, height);
    }

    /** Draws what is behind the slots: the line under the title by default. */
    protected void drawPanels(GuiGraphics graphics) {
        graphics.fill(leftPos + TITLE_X, topPos + RULE_Y, leftPos + imageWidth - TITLE_X, topPos + RULE_Y + 1, UiTheme.BORDER_FAINT);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, UiSkin.grandTitre(title), TITLE_X, TITLE_Y, UiTheme.TEXT_TITLE, true);
        graphics.drawString(font, UiSkin.texte(playerInventoryTitle), inventoryLabelX, inventoryLabelY, UiTheme.TEXT_TITLE, true);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        ui.layout(font, width, height);
        ui.render(new UiContext(graphics, font, mouseX, mouseY, partialTick));
        renderTooltip(graphics, mouseX, mouseY);
        if (menu.getCarried().isEmpty() && hoveredSlot == null) {
            ui.renderTooltip(graphics, font, mouseX, mouseY);
        }
    }

    // INPUT

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return ui.mouseClicked(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return ui.mouseReleased(mouseX, mouseY, button) || super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return ui.mouseScrolled(mouseX, mouseY, scrollX, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
