package net.ctd.ctdmod.season.seal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;

/**
 * What a seal remembers.
 *
 * @param chosen the beast it would call, by its number
 * @param called for each beast, the age of the world when it was last called, and how long it rests from then
 */
public record SealState(int chosen, List<Rest> called) {
    /** @param from age of the world */
    public record Rest(long from, int ticks) {
        private static final Rest NONE = new Rest(0, 0);
        private static final Codec<Rest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("from").forGetter(Rest::from), ExtraCodecs.NON_NEGATIVE_INT.fieldOf("ticks").forGetter(Rest::ticks)).apply(instance, Rest::new));
        private static final StreamCodec<ByteBuf, Rest> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Rest::from, ByteBufCodecs.VAR_INT, Rest::ticks, Rest::new);
    }

    private static final int KINDS = DivineKind.values().length;
    public static final SealState NEW = new SealState(0, Collections.nCopies(KINDS, Rest.NONE));
    public static final Codec<SealState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, KINDS - 1).fieldOf("chosen").forGetter(SealState::chosen),
            Rest.CODEC.listOf(KINDS, KINDS).fieldOf("called").forGetter(SealState::called)).apply(instance, SealState::new));
    public static final StreamCodec<ByteBuf, SealState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SealState::chosen, Rest.STREAM_CODEC.apply(ByteBufCodecs.list(KINDS)), SealState::called, SealState::new);

    public DivineKind kind() {
        return DivineKind.values()[Math.floorMod(chosen, KINDS)];
    }

    SealState next() {
        return new SealState((chosen + 1) % KINDS, called);
    }

    SealState calls(long age, int rests) {
        List<Rest> after = new ArrayList<>(called);
        after.set(kind().ordinal(), new Rest(age, rests));
        return new SealState(chosen, List.copyOf(after));
    }

    /** How much of its rest a beast has left, from 1 to 0. One that would have been called in the future is ready: the seal comes from another world. */
    public float rest(DivineKind beast, float age) {
        Rest rest = called.get(beast.ordinal());
        return rest.ticks == 0 || age < rest.from ? 0 : Mth.clamp(1 - (age - rest.from) / rest.ticks, 0, 1);
    }
}
