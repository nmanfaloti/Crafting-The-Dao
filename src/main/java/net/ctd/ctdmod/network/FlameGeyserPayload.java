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

/** Server to clients: a geyser of fire bursts out of the ground. */
public record FlameGeyserPayload(Vec3 at, ResourceLocation flame, float power) implements CustomPacketPayload {
    public static final Type<FlameGeyserPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame_geyser"));

    /** Farther than this, in blocks, nobody is told. */
    public static final double RADIUS = 48;

    public static final StreamCodec<RegistryFriendlyByteBuf, FlameGeyserPayload> STREAM_CODEC = StreamCodec.composite(
        StreamCodec.of((buf, v) -> buf.writeVec3(v), buf -> buf.readVec3()), FlameGeyserPayload::at,
        ResourceLocation.STREAM_CODEC, FlameGeyserPayload::flame,
        ByteBufCodecs.FLOAT, FlameGeyserPayload::power,
        FlameGeyserPayload::new);

    @Override
    public Type<FlameGeyserPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(FlameGeyserPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> FlameFx.geyser(payload));
        }
    }
}
