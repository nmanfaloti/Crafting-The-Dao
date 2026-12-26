package net.ctd.ctdmod.client.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/**
 * Element that lays out other elements in a row or a column, and sizes itself around them.
 * Containers can be nested to build any layout:
 *
 * <pre>{@code
 * UiContainer.row(8,
 *     UiContainer.column(4, label, otherLabel),
 *     gauge)
 * }</pre>
 */
public class UiContainer extends UiElement {
    public enum Direction {
        ROW, COLUMN
    }

    /** Where children are placed across the layout direction. */
    public enum Align {
        START, CENTER, END
    }

    private final Direction direction;
    private final List<UiElement> children = new ArrayList<>();
    private int gap;
    private int padding;
    private Align align = Align.START;
    private boolean batched;

    public UiContainer(Direction direction, int gap) {
        this.direction = direction;
        this.gap = gap;
    }

    public static UiContainer row(int gap, UiElement... children) {
        return new UiContainer(Direction.ROW, gap).add(children);
    }

    public static UiContainer column(int gap, UiElement... children) {
        return new UiContainer(Direction.COLUMN, gap).add(children);
    }

    public UiContainer add(UiElement... elements) {
        Collections.addAll(children, elements);
        return this;
    }

    public UiContainer padding(int padding) {
        this.padding = padding;
        return this;
    }

    public UiContainer align(Align align) {
        this.align = align;
        return this;
    }

    /**
     * Draws all that is in it at once, which is much faster. Only for texts, buttons and flat colours: a picture or an
     * item in it would be drawn under them. Not inside another one.
     */
    public UiContainer batched() {
        this.batched = true;
        return this;
    }

    public List<UiElement> children() {
        return Collections.unmodifiableList(children);
    }

    // LAYOUT

    @Override
    public void measure(Font font) {
        int main = 0;
        int cross = 0;
        int count = 0;
        for (UiElement child : children) {
            if (!child.isVisible()) {
                continue;
            }
            child.measure(font);
            main += direction == Direction.ROW ? child.width() : child.height();
            cross = Math.max(cross, direction == Direction.ROW ? child.height() : child.width());
            count++;
        }
        main += Math.max(0, count - 1) * gap;
        if (direction == Direction.ROW) {
            width = main + padding * 2;
            height = cross + padding * 2;
        } else {
            width = cross + padding * 2;
            height = main + padding * 2;
        }
    }

    @Override
    public void setPosition(int x, int y) {
        moveTo(x, y);
        layoutChildren(x, y);
    }

    /** Places the children as if the container's top-left corner were at ({@code x}, {@code y}). */
    protected void layoutChildren(int x, int y) {
        int crossSize = (direction == Direction.ROW ? height : width) - padding * 2;
        int cursor = direction == Direction.ROW ? x + padding : y + padding;
        for (UiElement child : children) {
            if (!child.isVisible()) {
                continue;
            }
            int childCross = direction == Direction.ROW ? child.height() : child.width();
            int offset = switch (align) {
                case START -> 0;
                case CENTER -> (crossSize - childCross) / 2;
                case END -> crossSize - childCross;
            };
            if (direction == Direction.ROW) {
                child.setPosition(cursor, y + padding + offset);
                cursor += child.width() + gap;
            } else {
                child.setPosition(x + padding + offset, cursor);
                cursor += child.height() + gap;
            }
        }
    }

    // RENDER AND INPUT

    @Override
    public void render(UiContext context) {
        if (batched) {
            context.graphics().drawManaged(() -> renderChildren(context));
        } else {
            renderChildren(context);
        }
    }

    private void renderChildren(UiContext context) {
        for (UiElement child : children) {
            if (context.shows(child) && child.isVisible()) {
                child.render(context);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (UiElement child : children) {
            if (child.isVisible() && child.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        for (UiElement child : children) {
            if (child.isVisible() && child.mouseReleased(mouseX, mouseY, button)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        for (UiElement child : children) {
            if (child.isVisible() && child.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    @Override
    public List<Component> tooltipAt(double mouseX, double mouseY) {
        for (UiElement child : children) {
            if (child.isVisible()) {
                List<Component> lines = child.tooltipAt(mouseX, mouseY);
                if (lines != null) {
                    return lines;
                }
            }
        }
        return super.tooltipAt(mouseX, mouseY);
    }
}
