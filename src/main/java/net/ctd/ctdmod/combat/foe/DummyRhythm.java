package net.ctd.ctdmod.combat.foe;

import net.minecraft.network.chat.Component;

/** How often a training dummy strikes. */
public enum DummyRhythm {
    SLOW(50), STEADY(28), FAST(12);

    private final int pause;

    DummyRhythm(int pause) {
        this.pause = pause;
    }

    /** Ticks between two blows. */
    public int pause() {
        return pause;
    }

    public DummyRhythm next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public Component displayName() {
        return Component.translatable("combat.ctdmod.dummy.rhythm." + name().toLowerCase(java.util.Locale.ROOT));
    }
}
