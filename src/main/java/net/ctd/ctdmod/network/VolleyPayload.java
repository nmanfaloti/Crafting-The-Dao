package net.ctd.ctdmod.network;

import java.util.List;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.DaggerVolley;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: hidden blades leave the hands of someone. See {@link net.ctd.ctdmod.combat.feat.VolleyFeat}. @param ends where each one ends */
public record VolleyPayload(int entity, Vec3 start, List<Vec3> ends, int out, int stays, int back, float size) implements CustomPacketPayload {
    public static final Type<VolleyPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "volley"));
    private static final StreamCodec<ByteBuf, Vec3> PLACE = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, VolleyPayload> STREAM_CODEC = StreamCodec.of((out, told) -> {
        out.writeVarInt(told.entity);
        PLACE.encode(out, told.start);
        PLACE.apply(ByteBufCodecs.list()).encode(out, told.ends);
        out.writeVarInt(told.out);
        out.writeVarInt(told.stays);
        out.writeVarInt(told.back);
        out.writeFloat(told.size);
    }, in -> new VolleyPayload(in.readVarInt(), PLACE.decode(in), PLACE.apply(ByteBufCodecs.list()).decode(in), in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readFloat()));

    @Override
    public Type<VolleyPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(VolleyPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> DaggerVolley.launch(context.player().level(), payload));
        }
    }
}
