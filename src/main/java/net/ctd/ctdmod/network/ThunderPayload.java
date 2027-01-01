package net.ctd.ctdmod.network;

import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.ThunderStrike;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: someone calls lightning on these places. */
public record ThunderPayload(int author, List<Strike> strikes) implements CustomPacketPayload {
    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> PLACE = StreamCodec.of(RegistryFriendlyByteBuf::writeVec3, RegistryFriendlyByteBuf::readVec3);

    /** @param at on the ground @param after ticks before it falls */
    public record Strike(Vec3 at, float radius, int after) {
        static final StreamCodec<RegistryFriendlyByteBuf, Strike> STREAM_CODEC = StreamCodec.composite(
            PLACE, Strike::at, ByteBufCodecs.FLOAT, Strike::radius, ByteBufCodecs.VAR_INT, Strike::after, Strike::new);
    }

    public static final Type<ThunderPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "thunder"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ThunderPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ThunderPayload::author, Strike.STREAM_CODEC.apply(ByteBufCodecs.list()), ThunderPayload::strikes, ThunderPayload::new);

    @Override
    public Type<ThunderPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ThunderPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ThunderStrike.call(context.player().level(), payload));
        }
    }
}
