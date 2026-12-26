package net.ctd.ctdmod.formation.guest;

import java.util.HashSet;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A player invited by another one.
 *
 * @param name last known name of this player
 */
public record Guest(String name, Set<GuestRight> rights) {
    /** The guests saved before there were rights only had a name. */
    static final Codec<Guest> CODEC = Codec.withAlternative(RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(Guest::name),
            GuestRight.SET_CODEC.fieldOf("rights").forGetter(Guest::rights)
    ).apply(instance, Guest::new)), Codec.STRING.xmap(Guest::new, Guest::name));

    public static final StreamCodec<ByteBuf, Guest> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Guest::name,
            GuestRight.SET_STREAM_CODEC, Guest::rights,
            Guest::new);

    /** A new guest. */
    Guest(String name) {
        this(name, GuestRight.USUAL);
    }

    Guest named(String newName) {
        return new Guest(newName, rights);
    }

    /** Gives a right, or takes it back if the guest has it. */
    Guest toggled(GuestRight right) {
        Set<GuestRight> changed = new HashSet<>(rights);
        if (!changed.remove(right)) {
            changed.add(right);
        }
        return new Guest(name, Set.copyOf(changed));
    }
}
