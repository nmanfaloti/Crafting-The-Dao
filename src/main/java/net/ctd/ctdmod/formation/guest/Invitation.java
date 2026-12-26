package net.ctd.ctdmod.formation.guest;

import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * An invitation, as the guest knows it.
 *
 * @param end    time of the game when it ends, {@link #NEVER} while it holds
 * @param rights what the guest may do with the formations
 */
record Invitation(long end, Set<GuestRight> rights) {
    static final long NEVER = Long.MAX_VALUE;

    /** Those saved before there were rights only had an end. */
    static final Codec<Invitation> CODEC = Codec.withAlternative(RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("end").forGetter(Invitation::end),
            GuestRight.SET_CODEC.fieldOf("rights").forGetter(Invitation::rights)
    ).apply(instance, Invitation::new)),
            Codec.LONG.xmap(end -> new Invitation(end, GuestRight.USUAL), Invitation::end));

    static final StreamCodec<ByteBuf, Invitation> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, Invitation::end,
            GuestRight.SET_STREAM_CODEC, Invitation::rights,
            Invitation::new);

    /** Whether it still holds, and is not only ending. */
    boolean holds() {
        return end == NEVER;
    }
}
