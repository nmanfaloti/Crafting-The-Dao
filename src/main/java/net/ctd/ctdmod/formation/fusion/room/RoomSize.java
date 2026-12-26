package net.ctd.ctdmod.formation.fusion.room;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * How large a secret room is inside, in blocks.
 *
 * @param width  of its square floor: an odd number, as its gate stands in the middle of a side
 * @param height over its floor
 */
public record RoomSize(int width, int height) {
    /** Before it is built. */
    static final RoomSize NONE = new RoomSize(0, 0);
    /** What can be seen from its gate. */
    private static final int MAX_WIDTH = 31;
    private static final int MAX_HEIGHT = 24;

    public static final Codec<RoomSize> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, MAX_WIDTH).fieldOf("width").forGetter(RoomSize::width),
            Codec.intRange(0, MAX_HEIGHT).fieldOf("height").forGetter(RoomSize::height)
    ).apply(instance, RoomSize::new));

    /** The smallest size that holds both: a room never shrinks. */
    RoomSize with(RoomSize other) {
        return new RoomSize(Math.max(width, other.width), Math.max(height, other.height));
    }
}
