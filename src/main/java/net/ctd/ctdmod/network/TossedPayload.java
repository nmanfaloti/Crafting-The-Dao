package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.TossedAction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to the client of a player: a blow has just thrown them in the air. */
public record TossedPayload() implements CustomPacketPayload {
    public static final TossedPayload INSTANCE = new TossedPayload();
    public static final Type<TossedPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "tossed"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TossedPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<TossedPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(TossedPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> Fighter.of(context.player()).begin(new TossedAction()));
        }
    }
}
