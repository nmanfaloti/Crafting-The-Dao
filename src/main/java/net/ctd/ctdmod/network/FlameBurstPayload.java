package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.flame.FlameFx;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: a thrown flame bursts. */
public record FlameBurstPayload(Vec3 at, ResourceLocation flame, float power, float radius) implements CustomPacketPayload {
    public static final Type<FlameBurstPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame_burst"));

    /** Farther than this, in blocks, nobody is told. */
    public static final double RADIUS = 64;
    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC3 = StreamCodec.of(
        (buf, v) -> buf.writeVec3(v), buf -> buf.readVec3());

    public static final StreamCodec<RegistryFriendlyByteBuf, FlameBurstPayload> STREAM_CODEC = StreamCodec.composite(
        VEC3, FlameBurstPayload::at,
        ResourceLocation.STREAM_CODEC, FlameBurstPayload::flame,
        ByteBufCodecs.FLOAT, FlameBurstPayload::power,
        ByteBufCodecs.FLOAT, FlameBurstPayload::radius,
        FlameBurstPayload::new);

    @Override
    public Type<FlameBurstPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(FlameBurstPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> FlameFx.burst(payload));
        }
    }
}
