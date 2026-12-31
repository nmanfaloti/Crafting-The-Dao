package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.StuckTalisman;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: a talisman sticks to someone. @param left ticks it still waits, 0 when it is spent */
public record TalismanPayload(int author, int target, int left) implements CustomPacketPayload {
    public static final Type<TalismanPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "talisman"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TalismanPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, TalismanPayload::author, ByteBufCodecs.VAR_INT, TalismanPayload::target, ByteBufCodecs.VAR_INT, TalismanPayload::left, TalismanPayload::new);

    @Override
    public Type<TalismanPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(TalismanPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> StuckTalisman.tell(context.player().level(), payload));
        }
    }
}
