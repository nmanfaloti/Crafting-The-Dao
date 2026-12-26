package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.LockedSlot;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the place of the inventory whose item is away, or {@link LockedSlot#NONE}. */
public record LockedSlotPayload(int slot) implements CustomPacketPayload {
    public static final Type<LockedSlotPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "locked_slot"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LockedSlotPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, LockedSlotPayload::slot, LockedSlotPayload::new);

    @Override
    public Type<LockedSlotPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(LockedSlotPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> LockedSlot.set(context.player(), payload.slot()));
        }
    }
}
