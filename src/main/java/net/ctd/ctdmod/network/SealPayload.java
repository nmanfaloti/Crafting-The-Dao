package net.ctd.ctdmod.network;

import java.util.List;
import java.util.Optional;

import org.joml.Vector3f;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.SealMarks;
import net.ctd.ctdmod.skill.effect.SealSpot;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: the points of light on a body.
 *
 * @param caster whose finger it was, or {@link #NOBODY}
 * @param points those that are lit, in their order: none when they go out
 * @param next   the place of the one to aim at, for whoever lit some
 * @param ticks  before they do, or before the seal ends
 */
public record SealPayload(int target, int caster, List<SealSpot> points, Optional<Vector3f> next, boolean sealed, int ticks) implements CustomPacketPayload {
    public static final int NOBODY = -1;
    public static final Type<SealPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "seal"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SealPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, SealPayload::target, ByteBufCodecs.VAR_INT, SealPayload::caster, SealSpot.STREAM_CODEC.apply(ByteBufCodecs.list()), SealPayload::points,
        ByteBufCodecs.optional(ByteBufCodecs.VECTOR3F), SealPayload::next,
        ByteBufCodecs.BOOL, SealPayload::sealed, ByteBufCodecs.VAR_INT, SealPayload::ticks, SealPayload::new);

    @Override
    public Type<SealPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SealPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> SealMarks.show(payload));
        }
    }
}
