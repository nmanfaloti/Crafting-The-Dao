package net.ctd.ctdmod.client.page;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;

/**
 * Where another name is written for one of the things of a list. It only shows meanwhile.
 *
 * @param <T> what tells the things apart
 */
public final class PageNaming<T> {
    /** The words around the field. */
    public record Texts(Component hint, Component apply) {
    }

    private static final int GAP = 3;
    private static final int BUTTON_WIDTH = 60;

    private final UiTextField field;
    private final BiConsumer<T, String> rename;
    private final Consumer<GuiEventListener> focus;
    private final UiElement element;
    @Nullable
    private T named;

    /**
     * @param rename called with the thing and its new name
     * @param focus  makes the screen send the keys to something, or to nothing with {@code null}
     * @param before the one it takes the place of when the screen changes size
     */
    public PageNaming(Font font, int width, int maxLength, Texts texts, BiConsumer<T, String> rename,
            Consumer<GuiEventListener> focus, @Nullable PageNaming<T> before) {
        this.rename = rename;
        this.focus = focus;
        named = before == null ? null : before.named;
        field = Page.field(font, width - BUTTON_WIDTH - GAP, texts.hint(), maxLength);
        element = UiContainer.row(GAP, field, Page.button(BUTTON_WIDTH, texts.apply(), this::apply))
                .visibleWhen(this::isWriting);
        showField();
    }

    /** To give to the screen. */
    public UiTextField field() {
        return field;
    }

    public UiElement element() {
        return element;
    }

    public boolean isWriting() {
        return named != null;
    }

    public boolean isAbout(T thing) {
        return thing.equals(named);
    }

    /** What is being named, or {@code null}. */
    @Nullable
    public T named() {
        return named;
    }

    public void start(T thing, String name) {
        named = thing;
        field.box().setValue(name);
        showField();
        focus.accept(field.box());
    }

    /** Gives the name that is written. */
    public void apply() {
        if (named != null) {
            rename.accept(named, field.box().getValue());
            named = null;
            showField();
            focus.accept(null);
        }
    }

    /** A hidden field must not take the clicks. */
    private void showField() {
        field.box().setVisible(isWriting());
    }
}
