package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Opening;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to the client of a player: what they have just earned. */
public record OpeningPayload(Opening opening) implements CustomPacketPayload {
    public static final Type<OpeningPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "opening"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpeningPayload> STREAM_CODEC =
        NeoForgeStreamCodecs.enumCodec(Opening.class).<RegistryFriendlyByteBuf>cast().map(OpeningPayload::new, OpeningPayload::opening);

    @Override
    public Type<OpeningPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(OpeningPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> Fighter.of(context.player()).openings().grant(payload.opening(), 0));
        }
    }
}
