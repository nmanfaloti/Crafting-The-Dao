package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.SealedCutLines;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: cuts wait on someone. @param count how many @param left ticks they still wait, 0 when they open */
public record SealedCutPayload(int author, int target, int count, int left) implements CustomPacketPayload {
    public static final Type<SealedCutPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sealed_cut"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SealedCutPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, SealedCutPayload::author, ByteBufCodecs.VAR_INT, SealedCutPayload::target,
        ByteBufCodecs.VAR_INT, SealedCutPayload::count, ByteBufCodecs.VAR_INT, SealedCutPayload::left, SealedCutPayload::new);

    @Override
    public Type<SealedCutPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SealedCutPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> SealedCutLines.tell(context.player().level(), payload));
        }
    }
}
