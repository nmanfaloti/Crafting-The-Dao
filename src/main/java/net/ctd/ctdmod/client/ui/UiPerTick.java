package net.ctd.ctdmod.client.ui;

import java.util.function.Supplier;

import net.minecraft.client.Minecraft;

/** A value that a screen asks for at each image, but that only changes with the ticks of the game. */
public final class UiPerTick<T> implements Supplier<T> {
    private static final long NEVER = Long.MIN_VALUE;

    private final Supplier<T> source;
    private T value;
    private long readAt = NEVER;

    public UiPerTick(Supplier<T> source) {
        this.source = source;
    }

    @Override
    public T get() {
        long now = Minecraft.getInstance().level.getGameTime();
        if (now != readAt) {
            readAt = now;
            value = source.get();
        }
        return value;
    }
}
