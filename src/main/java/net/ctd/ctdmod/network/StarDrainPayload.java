package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.StarDrainLight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: an open hand draws someone to it.
 *
 * @param drunk how much they drank so far, as a share of what they can stand
 */
public record StarDrainPayload(int caster, int target, State state, float drunk) implements CustomPacketPayload {
    public enum State {
        HELD,
        /** In time. */
        LET_GO, EXCESS, WALL, BROKEN
    }

    public static final Type<StarDrainPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "star_drain"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StarDrainPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, StarDrainPayload::caster, ByteBufCodecs.VAR_INT, StarDrainPayload::target,
        NeoForgeStreamCodecs.enumCodec(State.class), StarDrainPayload::state, ByteBufCodecs.FLOAT, StarDrainPayload::drunk, StarDrainPayload::new);

    @Override
    public Type<StarDrainPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(StarDrainPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> StarDrainLight.show(payload));
        }
    }
}
