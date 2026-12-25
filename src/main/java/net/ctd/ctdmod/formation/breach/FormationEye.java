package net.ctd.ctdmod.formation.breach;

import javax.annotation.Nullable;

import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.minigame.MiniGameSession;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/**
 * The weak point of a formation, in one of its corners. Only the server knows which one, and it is not saved: it is
 * drawn again when the world is loaded.
 */
public final class FormationEye {
    private static final int UNKNOWN = -1;

    private int corner = UNKNOWN;
    /** The last player who tried to breach it. */
    @Nullable
    private MiniGameSession attempt;

    BlockPos in(FormationShape shape, RandomSource random) {
        if (corner == UNKNOWN) {
            corner = random.nextInt(shape.corners().size());
        }
        return shape.corners().get(corner);
    }

    /** Goes to another corner. */
    void move(FormationShape shape, RandomSource random) {
        int count = shape.corners().size();
        corner = (corner + 1 + random.nextInt(count - 1)) % count;
    }

    void startAttempt(MiniGameSession session) {
        attempt = session;
    }

    /** Whether a player tries to breach it now. */
    boolean isAttempted() {
        return attempt != null && !attempt.hasEnded();
    }
}
