package net.ctd.ctdmod.client.ui.widget;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.minecraft.network.chat.Component;

/** One thing to choose among a few, all in sight: a row of buttons as wide as asked, the chosen one lit. */
public class UiChoice<T> extends UiContainer {
    private static final int GAP = 3;

    /** @param chosen read at each frame, so that it shows what was really accepted */
    public UiChoice(int width, int height, T[] values, Function<T, Component> label, ToIntFunction<T> color, Supplier<T> chosen, Consumer<T> onPick) {
        super(Direction.ROW, GAP);
        int each = (width - GAP * (values.length - 1)) / values.length;
        for (T value : values) {
            add(new UiButton(each, height, label.apply(value), () -> onPick.accept(value)).color(color.applyAsInt(value)).pickedWhen(() -> value.equals(chosen.get())));
        }
    }
}
