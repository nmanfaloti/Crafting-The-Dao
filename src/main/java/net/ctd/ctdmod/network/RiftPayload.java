package net.ctd.ctdmod.network;

import java.util.Optional;

import com.mojang.datafixers.util.Pair;
import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.teleportation.RiftStyle;
import net.ctd.ctdmod.formation.teleportation.RiftView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * Server to client: something happened to a rift of the player's dimension.
 *
 * @param style       what it looks like
 * @param center      centre of the formation where it stands
 * @param facing      its front
 * @param otherFacing front of the rift on the other side
 * @param age         ticks since it opened
 * @param view        what is on the other side, only with {@link Event#VIEW}
 */
public record RiftPayload(Event event, RiftStyle style, BlockPos center, Direction facing, Direction otherFacing,
        int age, Optional<RiftView> view) implements CustomPacketPayload {
    public enum Event {
        /** It opened, or the player came close enough to know about it. */
        OPEN,
        /** What is on the other side is known, or changed. */
        VIEW,
        /** Someone went through. */
        CROSSED,
        CLOSE
    }

    public static final Type<RiftPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "rift"));

    private static final StreamCodec<ByteBuf, Pair<Direction, Direction>> FACINGS = StreamCodec.composite(
            Direction.STREAM_CODEC, Pair::getFirst,
            Direction.STREAM_CODEC, Pair::getSecond,
            Pair::of);
    public static final StreamCodec<RegistryFriendlyByteBuf, RiftPayload> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(Event.class), RiftPayload::event,
            NeoForgeStreamCodecs.enumCodec(RiftStyle.class), RiftPayload::style,
            BlockPos.STREAM_CODEC, RiftPayload::center,
            FACINGS, payload -> Pair.of(payload.facing, payload.otherFacing),
            ByteBufCodecs.VAR_INT, RiftPayload::age,
            ByteBufCodecs.optional(RiftView.STREAM_CODEC), RiftPayload::view,
            (event, style, center, facings, age, view) -> new RiftPayload(event, style, center, facings.getFirst(),
                    facings.getSecond(), age, view));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
