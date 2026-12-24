package net.ctd.ctdmod.formation;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Engraved on a Guest Jade: who carries it is a friend of all the formations of this owner.
 *
 * @param ownerName to show it, even while the owner is offline
 */
public record GuestPass(UUID owner, String ownerName) {
    public static final Codec<GuestPass> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(GuestPass::owner),
            Codec.STRING.fieldOf("owner_name").forGetter(GuestPass::ownerName)
    ).apply(instance, GuestPass::new));

    public static final StreamCodec<ByteBuf, GuestPass> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, GuestPass::owner,
            ByteBufCodecs.STRING_UTF8, GuestPass::ownerName,
            GuestPass::new);
}
