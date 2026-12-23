package net.ctd.ctdmod.client.ui;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/**
 * Base of every UI element of the mod.
 * <p>
 * An element has a size, measured by {@link #measure}, and an absolute position on the screen,
 * given by its parent in {@link #setPosition}. Elements read what they show from suppliers, so a
 * screen is built once and stays up to date by itself.
 * <p>
 * To make a new kind of element, extend this class, compute the size in {@link #measure} and draw
 * in {@link #render}; override the input methods if it reacts to the mouse. Any element can show a
 * {@link #tooltip} when hovered.
 */
public abstract class UiElement {
    private int x;
    private int y;
    protected int width;
    protected int height;
    private BooleanSupplier visible = () -> true;
    @Nullable
    private Supplier<List<Component>> tooltip;

    /**
     * Computes {@link #width} and {@link #height}. Called before every layout; elements whose size
     * depends on their contents (texts, containers) recompute it here.
     */
    public void measure(Font font) {
    }

    /** Draws the element at its position. Only called when visible. */
    public abstract void render(UiContext context);

    // INPUT (return true when the event is used)

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return false;
    }

    // TOOLTIP

    /** Shows these lines when the mouse is over the element. */
    @SuppressWarnings("unchecked")
    public <T extends UiElement> T tooltip(Supplier<List<Component>> lines) {
        this.tooltip = lines;
        return (T) this;
    }

    public <T extends UiElement> T tooltip(Component line) {
        return tooltip(() -> List.of(line));
    }

    /**
     * The tooltip to show for the mouse position, or {@code null}. Containers return the one of
     * the hovered child first, so the most precise tooltip wins.
     */
    @Nullable
    public List<Component> tooltipAt(double mouseX, double mouseY) {
        return tooltip != null && isMouseOver(mouseX, mouseY) ? tooltip.get() : null;
    }

    // POSITION AND SIZE

    /** Places the element. Containers override it to place their children. */
    public void setPosition(int x, int y) {
        moveTo(x, y);
    }

    /** Sets the position of this element only. */
    protected final void moveTo(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** Sets a fixed size. */
    @SuppressWarnings("unchecked")
    public <T extends UiElement> T size(int width, int height) {
        this.width = width;
        this.height = height;
        return (T) this;
    }

    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    // VISIBILITY

    /** Shows the element only while the condition holds. Hidden elements take no room. */
    @SuppressWarnings("unchecked")
    public <T extends UiElement> T visibleWhen(BooleanSupplier condition) {
        this.visible = condition;
        return (T) this;
    }

    public boolean isVisible() {
        return visible.getAsBoolean();
    }
}
