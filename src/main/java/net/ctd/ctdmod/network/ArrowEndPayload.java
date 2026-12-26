package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.ArrowFlight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: what stopped an arrow, and where. */
public record ArrowEndPayload(int id, Vec3 at, End how) implements CustomPacketPayload {
    /** In a wall, in someone, turned aside by a weapon, or nowhere: too far. */
    public enum End { STUCK, FLESH, TURNED, LOST }

    public static final Type<ArrowEndPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "arrow_end"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArrowEndPayload> STREAM_CODEC = StreamCodec.of((buf, end) -> {
        buf.writeVarInt(end.id);
        buf.writeVec3(end.at);
        buf.writeEnum(end.how);
    }, buf -> new ArrowEndPayload(buf.readVarInt(), buf.readVec3(), buf.readEnum(End.class)));

    @Override
    public Type<ArrowEndPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ArrowEndPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ArrowFlight.stop(payload));
        }
    }
}
