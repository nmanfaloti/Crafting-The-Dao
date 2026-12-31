package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.SnareNest;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: someone left a snare somewhere, or it closes. @param left ticks it still waits */
public record SnarePayload(int author, Vec3 at, float radius, int left, boolean sprung) implements CustomPacketPayload {
    public static final Type<SnarePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "snare"));
    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> PLACE = StreamCodec.of(RegistryFriendlyByteBuf::writeVec3, RegistryFriendlyByteBuf::readVec3);
    public static final StreamCodec<RegistryFriendlyByteBuf, SnarePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, SnarePayload::author, PLACE, SnarePayload::at, ByteBufCodecs.FLOAT, SnarePayload::radius,
        ByteBufCodecs.VAR_INT, SnarePayload::left, ByteBufCodecs.BOOL, SnarePayload::sprung, SnarePayload::new);

    @Override
    public Type<SnarePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SnarePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> SnareNest.tell(context.player().level(), payload));
        }
    }
}
