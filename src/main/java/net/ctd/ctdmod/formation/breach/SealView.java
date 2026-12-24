package net.ctd.ctdmod.formation.breach;

import java.util.List;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What the client needs to draw the seal. The angles are in turns.
 *
 * @param tick     age of the game, sent back with each move so that the server knows what the player saw
 * @param crossed  how many rings the spark crossed
 * @param opening  width of the openings
 * @param wheel    angle of the wheel of elements in the middle
 * @param lastMove what the last move did
 * @param moveTick when it was
 */
public record SealView(int tick, int ticksLeft, int totalTicks, int mistakes, int maxMistakes, int crossed, float spark,
        float opening, List<Ring> rings, float wheel, Memory memory, Move lastMove, int moveTick) {
    /** What a move did. */
    public enum Move {
        NONE, CROSSED, WALL, FALSE_OPENING, RIGHT_ELEMENT, WRONG_ELEMENT;

        static final StreamCodec<ByteBuf, Move> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.map(i -> values()[i], Move::ordinal);

        public boolean isMistake() {
            return this == WALL || this == FALSE_OPENING || this == WRONG_ELEMENT;
        }
    }

    /**
     * @param place where its middle is on its ring
     * @param late  how late its glow is on the heart of the seal, as a share of a beat. 0 for the true one
     */
    public record Opening(float place, float late) {
        boolean isTrue() {
            return late == 0;
        }

        static final StreamCodec<ByteBuf, Opening> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, Opening::place, ByteBufCodecs.FLOAT, Opening::late, Opening::new);
    }

    /** The first one is on the outside. */
    public record Ring(float angle, List<Opening> openings) {
        static final StreamCodec<ByteBuf, Ring> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, Ring::angle, Opening.STREAM_CODEC.apply(ByteBufCodecs.list()), Ring::openings,
                Ring::new);
    }

    /**
     * @param shown  the element to remember now, or -1
     * @param found  how many were chosen again
     * @param length how many there are
     */
    public record Memory(boolean showing, int shown, int found, int length) {
        static final StreamCodec<ByteBuf, Memory> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Memory::showing, ByteBufCodecs.VAR_INT, Memory::shown,
                ByteBufCodecs.VAR_INT, Memory::found, ByteBufCodecs.VAR_INT, Memory::length, Memory::new);
    }

    public static final StreamCodec<ByteBuf, SealView> STREAM_CODEC = StreamCodec.of(SealView::encode,
            SealView::decode);

    private static void encode(ByteBuf buf, SealView view) {
        for (int number : new int[] {view.tick, view.ticksLeft, view.totalTicks, view.mistakes, view.maxMistakes,
                view.crossed, view.moveTick}) {
            ByteBufCodecs.VAR_INT.encode(buf, number);
        }
        buf.writeFloat(view.spark).writeFloat(view.opening).writeFloat(view.wheel);
        Ring.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, view.rings);
        Memory.STREAM_CODEC.encode(buf, view.memory);
        Move.STREAM_CODEC.encode(buf, view.lastMove);
    }

    private static SealView decode(ByteBuf buf) {
        int[] numbers = new int[7];
        for (int i = 0; i < numbers.length; i++) {
            numbers[i] = ByteBufCodecs.VAR_INT.decode(buf);
        }
        float spark = buf.readFloat();
        float opening = buf.readFloat();
        float wheel = buf.readFloat();
        return new SealView(numbers[0], numbers[1], numbers[2], numbers[3], numbers[4], numbers[5], spark, opening,
                Ring.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf), wheel, Memory.STREAM_CODEC.decode(buf),
                Move.STREAM_CODEC.decode(buf), numbers[6]);
    }

    /** Whether the spark is in the middle. */
    public boolean isInMiddle() {
        return crossed >= rings.size();
    }
}
