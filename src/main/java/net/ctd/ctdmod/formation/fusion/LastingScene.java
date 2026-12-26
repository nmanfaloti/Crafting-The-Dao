package net.ctd.ctdmod.formation.fusion;

import net.minecraft.SharedConstants;
import net.minecraft.server.level.ServerLevel;

/**
 * Something the players see for as long as a power wants. They are told again from time to time: some only came now.
 */
public final class LastingScene {
    private static final int RENEWAL_TICKS = 5 * SharedConstants.TICKS_PER_SECOND;
    /** How long it lasts for a player who is not told again. */
    public static final int TICKS = RENEWAL_TICKS + 30;

    private final Fusion fusion;
    private boolean shown;
    private long shownAt;

    LastingScene(Fusion fusion) {
        this.fusion = fusion;
    }

    /** It is seen now. */
    void keep(ServerLevel level) {
        long time = level.getGameTime();
        if (!shown || time - shownAt >= RENEWAL_TICKS) {
            shown = true;
            shownAt = time;
            fusion.show(level, fusion.middle());
        }
    }

    /** It is not seen any more. */
    void end() {
        if (shown) {
            shown = false;
            fusion.hide(fusion.level(), fusion.middle());
        }
    }
}
