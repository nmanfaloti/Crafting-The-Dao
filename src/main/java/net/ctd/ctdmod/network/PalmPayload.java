package net.ctd.ctdmod.network;

import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.TaijiDiscs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * Server to clients: the disc between the palms of someone.
 *
 * @param held the projectiles in it, or those it just gave back
 * @param room how many it can hold
 */
public record PalmPayload(int caster, State state, List<Integer> held, int room) implements CustomPacketPayload {
    public enum State {
        OPEN, SWALLOWED,
        /** At the right moment. */
        CAUGHT, GIVEN, GONE
    }

    public static final Type<PalmPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "palm"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PalmPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, PalmPayload::caster, NeoForgeStreamCodecs.enumCodec(State.class), PalmPayload::state,
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), PalmPayload::held, ByteBufCodecs.VAR_INT, PalmPayload::room, PalmPayload::new);

    @Override
    public Type<PalmPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(PalmPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> TaijiDiscs.show(payload));
        }
    }
}
