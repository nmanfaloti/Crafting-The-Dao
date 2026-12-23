package net.ctd.ctdmod.minigame;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Why a mini-game ended, given to the {@link MiniGameHost} and sent to the client. */
public enum MiniGameEndReason {
    /** The game reported {@link MiniGameStatus#COMPLETED}. */
    COMPLETED,
    /** The game reported {@link MiniGameStatus#FAILED}. */
    FAILED,
    /**
     * The game was interrupted: the player closed the screen, walked away, logged out, the host
     * became invalid (block broken, flame put out...) or the server stopped.
     */
    ABORTED;

    public static final StreamCodec<ByteBuf, MiniGameEndReason> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(i -> values()[i], MiniGameEndReason::ordinal);

    static MiniGameEndReason from(MiniGameStatus status) {
        return status == MiniGameStatus.COMPLETED ? COMPLETED : FAILED;
    }
}
