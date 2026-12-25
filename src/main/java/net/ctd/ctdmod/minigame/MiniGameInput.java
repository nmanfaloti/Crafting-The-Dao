package net.ctd.ctdmod.minigame;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * An input from the player to a mini-game, generic enough for every game:
 * <ul>
 * <li>a hold-to-heat game uses {@code PRESS}/{@code RELEASE} on channel 0;</li>
 * <li>a timing game (forge) uses {@code PRESS} on channel 0;</li>
 * <li>a rhythm game can use one channel per lane, and {@code value} for a position.</li>
 * </ul>
 *
 * @param action  what happened
 * @param channel which control of the game (0 = the main one)
 * @param value   optional extra data (position, strength...), 0 when unused
 */
public record MiniGameInput(Action action, int channel, float value) {
    public enum Action {
        PRESS, RELEASE,
        /** The player wants to stop playing. Handled by the framework, never sent to the game. */
        ABORT
    }

    /** The main control of the game. */
    public static final int PRIMARY = 0;
    /** A second control, for games that need one. */
    public static final int SECONDARY = 1;
    /** Choosing one thing among several: {@link #value} is its number. */
    public static final int CHOICE = 2;

    public static final StreamCodec<ByteBuf, MiniGameInput> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Action.values()[i], Action::ordinal), MiniGameInput::action,
            ByteBufCodecs.VAR_INT, MiniGameInput::channel,
            ByteBufCodecs.FLOAT, MiniGameInput::value,
            MiniGameInput::new);

    public static MiniGameInput press(int channel) {
        return new MiniGameInput(Action.PRESS, channel, 0f);
    }

    public static MiniGameInput press(int channel, float value) {
        return new MiniGameInput(Action.PRESS, channel, value);
    }

    public static MiniGameInput choose(int number) {
        return new MiniGameInput(Action.PRESS, CHOICE, number);
    }

    public static MiniGameInput release(int channel) {
        return new MiniGameInput(Action.RELEASE, channel, 0f);
    }

    public static MiniGameInput abort() {
        return new MiniGameInput(Action.ABORT, PRIMARY, 0f);
    }

    public boolean isPress(int channel) {
        return action == Action.PRESS && this.channel == channel;
    }

    public boolean isRelease(int channel) {
        return action == Action.RELEASE && this.channel == channel;
    }
}
