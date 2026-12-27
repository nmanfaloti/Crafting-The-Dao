package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.art.CrescentFlight;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.ctd.ctdmod.skill.art.shape.CrescentShape;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: a crescent of Qi leaves. @param from on the ground @param way level, of length 1 @param index which one of those of the same art */
public record CrescentPayload(int id, Vec3 from, Vec3 way, CrescentShape shape, ArtColor color, String look, int index) implements CustomPacketPayload {
    public static final Type<CrescentPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "crescent"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CrescentPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeVarInt(told.id);
        buf.writeVec3(told.from);
        buf.writeVec3(told.way);
        CrescentShape.STREAM_CODEC.encode(buf, told.shape);
        ArtColor.STREAM_CODEC.encode(buf, told.color);
        buf.writeUtf(told.look);
        buf.writeVarInt(told.index);
    }, buf -> new CrescentPayload(buf.readVarInt(), buf.readVec3(), buf.readVec3(), CrescentShape.STREAM_CODEC.decode(buf), ArtColor.STREAM_CODEC.decode(buf), buf.readUtf(), buf.readVarInt()));

    @Override
    public Type<CrescentPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(CrescentPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> CrescentFlight.leave(context.player().level(), payload));
        }
    }
}
