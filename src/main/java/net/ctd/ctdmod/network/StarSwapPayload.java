package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.StarSwapLight;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: two bodies change places.
 *
 * @param from where the caster was, and {@code to} where the target was
 */
public record StarSwapPayload(int caster, int target, State state, Vec3 from, Vec3 to) implements CustomPacketPayload {
    public enum State { BEGUN, SWAPPED, GONE }

    public static final Type<StarSwapPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "star_swap"));

    private static final StreamCodec<FriendlyByteBuf, Vec3> PLACE = StreamCodec.of(FriendlyByteBuf::writeVec3, FriendlyByteBuf::readVec3);

    public static final StreamCodec<RegistryFriendlyByteBuf, StarSwapPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, StarSwapPayload::caster, ByteBufCodecs.VAR_INT, StarSwapPayload::target,
        NeoForgeStreamCodecs.enumCodec(State.class), StarSwapPayload::state, PLACE, StarSwapPayload::from, PLACE, StarSwapPayload::to, StarSwapPayload::new);

    @Override
    public Type<StarSwapPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(StarSwapPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> StarSwapLight.show(payload));
        }
    }
}
