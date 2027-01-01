package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.BlackFireGlow;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: black fire on the ground. @param left ticks it burns; 0 when it goes out, {@link #CLAIMED} when it runs back to its author */
public record BlackFirePayload(int author, int number, Vec3 place, float radius, int left) implements CustomPacketPayload {
    public static final int CLAIMED = -1;
    public static final Type<BlackFirePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "black_fire"));
    private static final StreamCodec<io.netty.buffer.ByteBuf, Vec3> PLACE = StreamCodec.composite(
        ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, BlackFirePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, BlackFirePayload::author, ByteBufCodecs.VAR_INT, BlackFirePayload::number, PLACE, BlackFirePayload::place,
        ByteBufCodecs.FLOAT, BlackFirePayload::radius, ByteBufCodecs.VAR_INT, BlackFirePayload::left, BlackFirePayload::new);

    @Override
    public Type<BlackFirePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(BlackFirePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> BlackFireGlow.tell(context.player().level(), payload));
        }
    }
}
