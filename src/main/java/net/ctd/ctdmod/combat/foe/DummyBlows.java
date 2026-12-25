package net.ctd.ctdmod.combat.foe;

import net.ctd.ctdmod.combat.Signal;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/** What a training dummy strikes with. */
public enum DummyBlows {
    PLAIN, RED, GOLD, MIXED;

    private static final Signal[] ALL = {Signal.PLAIN, Signal.RED, Signal.GOLD};

    public Signal signal(RandomSource random) {
        return switch (this) {
            case RED -> Signal.RED;
            case GOLD -> Signal.GOLD;
            case MIXED -> ALL[random.nextInt(ALL.length)];
            default -> Signal.PLAIN;
        };
    }

    public Component displayName() {
        return Component.translatable("combat.ctdmod.dummy.blows." + name().toLowerCase(java.util.Locale.ROOT));
    }

    /** What to do against them. */
    public Component description() {
        return Component.translatable("combat.ctdmod.dummy.blows." + name().toLowerCase(java.util.Locale.ROOT) + ".tip");
    }
}
