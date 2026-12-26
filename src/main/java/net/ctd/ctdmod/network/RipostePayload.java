package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.MoonCut;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: someone who waited without a move has been struck, and answers. */
public record RipostePayload(int still, int attacker) implements CustomPacketPayload {
    public static final Type<RipostePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "riposte"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RipostePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, RipostePayload::still, ByteBufCodecs.VAR_INT, RipostePayload::attacker, RipostePayload::new);

    @Override
    public Type<RipostePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(RipostePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> MoonCut.answer(context.player(), payload.still(), payload.attacker()));
        }
    }
}
