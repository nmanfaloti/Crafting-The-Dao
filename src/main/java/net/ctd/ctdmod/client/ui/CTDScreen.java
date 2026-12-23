package net.ctd.ctdmod.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Base screen of the mod without an inventory, built from {@link UiElement}s. For a screen with
 * item slots, use {@link CTDContainerScreen}.
 * <p>
 * Subclasses build their elements once in {@link #build()} and place them with {@link #add}; the
 * screen measures and positions them every frame (so texts can change size), draws them, forwards
 * the mouse and shows tooltips. Vanilla widgets ({@code addRenderableWidget}) still work alongside.
 *
 * <pre>{@code
 * protected void build() {
 *     add(UiPanel.column(4,
 *             UiLabel.of(title).color(UiTheme.TEXT_TITLE),
 *             new UiProgressBar(120, 6, () -> progress),
 *             new UiButton(80, 20, Component.literal("OK"), this::onClose)),
 *         UiAnchor.CENTER, 0);
 * }
 * }</pre>
 */
public abstract class CTDScreen extends Screen {
    private final UiRoots ui = new UiRoots();

    protected CTDScreen(Component title) {
        super(title);
    }

    /** Creates the elements of the screen. Called on open and on every resize. */
    protected abstract void build();

    /** Adds a root element, placed on the screen by its anchor. */
    protected <T extends UiElement> T add(T element, UiAnchor anchor, int margin) {
        return ui.add(element, UiRoots.Placement.anchored(anchor, margin));
    }

    /** Adds a root element with a custom placement. */
    protected <T extends UiElement> T add(T element, UiRoots.Placement placement) {
        return ui.add(element, placement);
    }

    protected UiRoots ui() {
        return ui;
    }

    /** Whether the world behind is blurred and darkened (vanilla behaviour). */
    protected boolean blurBackground() {
        return true;
    }

    @Override
    protected void init() {
        super.init();
        ui.clear();
        build();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (blurBackground()) {
            super.renderBackground(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        ui.layout(font, width, height);
        ui.render(new UiContext(graphics, font, mouseX, mouseY, partialTick));
        ui.renderTooltip(graphics, font, mouseX, mouseY);
    }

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
