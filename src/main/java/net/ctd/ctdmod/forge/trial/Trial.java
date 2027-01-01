package net.ctd.ctdmod.forge.trial;

import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.network.RegistryFriendlyByteBuf;

/** One part of the forging, played on the server: it ends by itself and says how well it went. */
public interface Trial {
    /** What the world sees and hears of a gesture. */
    enum Event {
        PERFECT, GOOD, MISS
    }

    /** What the screen shows of a trial. */
    interface View {
        void write(RegistryFriendlyByteBuf buf);
    }

    void tick();

    void onInput(MiniGameInput input);

    boolean isOver();

    /** 0 (ruined) to 1. */
    float score();

    View view();

    /** Where the last gesture was on the piece, from the handle (0) to the tip (1). */
    default float along() {
        return 0.5f;
    }
}
