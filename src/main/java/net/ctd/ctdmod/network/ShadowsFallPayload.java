package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.ShadowFigure;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: the shadows someone left all strike, this many ticks from now. */
public record ShadowsFallPayload(int entity, int ticks) implements CustomPacketPayload {
    public static final Type<ShadowsFallPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "shadows_fall"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShadowsFallPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ShadowsFallPayload::entity, ByteBufCodecs.VAR_INT, ShadowsFallPayload::ticks, ShadowsFallPayload::new);

    @Override
    public Type<ShadowsFallPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ShadowsFallPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ShadowFigure.send(payload.entity(), payload.ticks()));
        }
    }
}
