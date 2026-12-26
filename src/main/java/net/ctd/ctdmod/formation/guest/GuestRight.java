package net.ctd.ctdmod.formation.guest;

import java.util.Arrays;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** What a guest may do with the formations of a player, besides being their friend. */
public enum GuestRight implements StringRepresentable {
    STORAGE("storage", true),
    TELEPORTATION("teleportation", true),
    /** Turning the formations on and off. */
    COMMAND("command", false);

    /** Those of a new guest, and of the players of the team. */
    public static final Set<GuestRight> USUAL = Arrays.stream(values()).filter(right -> right.usual)
            .collect(Collectors.toUnmodifiableSet());

    private static final Codec<GuestRight> CODEC = StringRepresentable.fromEnum(GuestRight::values);
    static final Codec<Set<GuestRight>> SET_CODEC = CODEC.listOf().xmap(Set::copyOf, rights -> rights.stream().sorted()
            .toList());

    private static final IntFunction<GuestRight> BY_ID =
            ByIdMap.continuous(GuestRight::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, GuestRight> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, GuestRight::ordinal);
    static final StreamCodec<ByteBuf, Set<GuestRight>> SET_STREAM_CODEC =
            STREAM_CODEC.apply(ByteBufCodecs.list()).map(Set::copyOf, rights -> rights.stream().toList());

    private final String name;
    private final boolean usual;

    GuestRight(String name, boolean usual) {
        this.name = name;
        this.usual = usual;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
