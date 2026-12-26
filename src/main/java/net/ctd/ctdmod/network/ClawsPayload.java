package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.ClawCuts;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: blades are torn out of someone, and all the cuts open together. @param size how long they are, in blocks */
public record ClawsPayload(int target, int striker, float size) implements CustomPacketPayload {
    public static final Type<ClawsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "claws"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClawsPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ClawsPayload::target, ByteBufCodecs.VAR_INT, ClawsPayload::striker, ByteBufCodecs.FLOAT, ClawsPayload::size, ClawsPayload::new);

    @Override
    public Type<ClawsPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ClawsPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ClawCuts.tear(context.player().level(), payload.target(), payload.striker(), payload.size()));
        }
    }
}
