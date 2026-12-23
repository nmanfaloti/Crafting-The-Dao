package net.ctd.ctdmod.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The top-level elements of a screen and where they go. Shared by {@link CTDScreen} and
 * {@link CTDContainerScreen}: it lays the elements out, draws them, forwards the mouse and shows
 * the tooltip of the hovered element.
 */
public final class UiRoots {
    /** Decides where a root element goes, once its size is known. */
    @FunctionalInterface
    public interface Placement {
        void place(UiElement element, int screenWidth, int screenHeight);

        /** At an anchor of the screen (corner, edge, centre), {@code margin} pixels from the edge. */
        static Placement anchored(UiAnchor anchor, int margin) {
            return (element, screenWidth, screenHeight) -> element.setPosition(
                    anchor.x(screenWidth, element.width(), margin),
                    anchor.y(screenHeight, element.height(), margin));
        }

        /** At a position computed every frame, e.g. relative to a container panel. */
        static Placement at(IntSupplier x, IntSupplier y) {
            return (element, screenWidth, screenHeight) -> element.setPosition(x.getAsInt(), y.getAsInt());
        }
    }

    private record Root(UiElement element, Placement placement) {
    }

    private final List<Root> roots = new ArrayList<>();

    public <T extends UiElement> T add(T element, Placement placement) {
        roots.add(new Root(element, placement));
        return element;
    }

    public void clear() {
        roots.clear();
    }

    /** Measures and places every visible element. Called every frame, so sizes may change. */
    public void layout(Font font, int screenWidth, int screenHeight) {
        for (Root root : roots) {
            if (root.element().isVisible()) {
                root.element().measure(font);
                root.placement().place(root.element(), screenWidth, screenHeight);
            }
        }
    }

    public void render(UiContext context) {
        for (Root root : roots) {
            if (root.element().isVisible()) {
                root.element().render(context);
            }
        }
    }

    /** Draws the tooltip of the element under the mouse, if any. */
    public void renderTooltip(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        for (int i = roots.size() - 1; i >= 0; i--) {
            UiElement element = roots.get(i).element();
            if (element.isVisible()) {
                List<Component> lines = element.tooltipAt(mouseX, mouseY);
                if (lines != null && !lines.isEmpty()) {
                    graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
                    return;
                }
            }
        }
    }

    // INPUT (the last added element is on top, so it gets the events first)

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = roots.size() - 1; i >= 0; i--) {
            UiElement element = roots.get(i).element();
            if (element.isVisible() && element.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        for (int i = roots.size() - 1; i >= 0; i--) {
            UiElement element = roots.get(i).element();
            if (element.isVisible() && element.mouseReleased(mouseX, mouseY, button)) {
                return true;
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        for (int i = roots.size() - 1; i >= 0; i--) {
            UiElement element = roots.get(i).element();
            if (element.isVisible() && element.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
                return true;
            }
        }
        return false;
    }
}
