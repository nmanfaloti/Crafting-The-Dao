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

/**
 * Server to clients: something of an attack comes down from the sky.
 *
 * @param from  where the attack is
 * @param to    where it lands
 * @param size  of the attack
 * @param ticks before it lands
 */
public record FlameFallPayload(Vec3 from, Vec3 to, ResourceLocation flame, float size, int ticks, int seed) implements CustomPacketPayload {
    public static final Type<FlameFallPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame_fall"));

    /** Farther than this, in blocks, nobody is told. */
    public static final double RADIUS = 96;

    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC3 = StreamCodec.of((buf, v) -> buf.writeVec3(v), buf -> buf.readVec3());

    public static final StreamCodec<RegistryFriendlyByteBuf, FlameFallPayload> STREAM_CODEC = StreamCodec.composite(
        VEC3, FlameFallPayload::from,
        VEC3, FlameFallPayload::to,
        ResourceLocation.STREAM_CODEC, FlameFallPayload::flame,
        ByteBufCodecs.FLOAT, FlameFallPayload::size,
        ByteBufCodecs.VAR_INT, FlameFallPayload::ticks,
        ByteBufCodecs.VAR_INT, FlameFallPayload::seed,
        FlameFallPayload::new);

    @Override
    public Type<FlameFallPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(FlameFallPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> FlameFx.fall(payload));
        }
    }
}
