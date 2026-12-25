package net.ctd.ctdmod.network;

import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.SwallowFlight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: swallows of light leave someone, one after the other. @param targets on whom each of them dives */
public record SwallowPayload(int entity, List<Integer> targets) implements CustomPacketPayload {
    public static final Type<SwallowPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "swallows"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwallowPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, SwallowPayload::entity, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), SwallowPayload::targets, SwallowPayload::new);

    @Override
    public Type<SwallowPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SwallowPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> SwallowFlight.launch(context.player().level(), payload.entity(), payload.targets()));
        }
    }
}
