package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.ArrowFlight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: an arrow leaves someone; each client then follows it alone. @param range in blocks */
public record ArrowPayload(int shooter, int id, Vec3 from, Vec3 speed, float gravity, float range, float size, boolean pierce) implements CustomPacketPayload {
    public static final Type<ArrowPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "arrow"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArrowPayload> STREAM_CODEC = StreamCodec.of((buf, arrow) -> {
        buf.writeVarInt(arrow.shooter);
        buf.writeVarInt(arrow.id);
        buf.writeVec3(arrow.from);
        buf.writeVec3(arrow.speed);
        buf.writeFloat(arrow.gravity);
        buf.writeFloat(arrow.range);
        buf.writeFloat(arrow.size);
        buf.writeBoolean(arrow.pierce);
    }, buf -> new ArrowPayload(buf.readVarInt(), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean()));

    @Override
    public Type<ArrowPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ArrowPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ArrowFlight.launch(context.player().level(), payload));
        }
    }
}
