package net.ctd.ctdmod.formation.teleportation;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * The first formation of a link, engraved on a Void Stone.
 *
 * @param center its centre
 * @param facing side where its rift will face
 * @param owner  who owned it, and so allowed the link
 */
public record VoidMark(GlobalPos center, Direction facing, UUID owner) {
    public static final Codec<VoidMark> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("center").forGetter(VoidMark::center),
            Direction.CODEC.fieldOf("facing").forGetter(VoidMark::facing),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(VoidMark::owner)
    ).apply(instance, VoidMark::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, VoidMark> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, VoidMark::center,
            Direction.STREAM_CODEC, VoidMark::facing,
            UUIDUtil.STREAM_CODEC, VoidMark::owner,
            VoidMark::new);
}
