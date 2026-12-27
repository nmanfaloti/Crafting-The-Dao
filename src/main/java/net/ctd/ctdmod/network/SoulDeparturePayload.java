package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.SoulFlight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to a client: their soul leaves their body, or is {@link #BACK}.
 *
 * @param ticks how long it may stay away
 * @param range how far it goes, in blocks
 */
public record SoulDeparturePayload(int ticks, float range) implements CustomPacketPayload {
    public static final SoulDeparturePayload BACK = new SoulDeparturePayload(0, 0);
    public static final Type<SoulDeparturePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "soul_departure"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SoulDeparturePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SoulDeparturePayload::ticks, ByteBufCodecs.FLOAT, SoulDeparturePayload::range, SoulDeparturePayload::new);

    @Override
    public Type<SoulDeparturePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SoulDeparturePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> SoulFlight.told(payload));
        }
    }
}
