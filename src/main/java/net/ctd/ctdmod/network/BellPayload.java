package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.BellsOfQi;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: what becomes of the bell around someone.
 *
 * @param filled how much of what it can take it has taken, 0 to 1
 * @param way    from the body to where a blow came from
 * @param reach  how far it rings, in blocks
 */
public record BellPayload(int caster, State state, float filled, Vec3 way, float reach) implements CustomPacketPayload {
    public enum State {
        OPEN, STRUCK, CRACKED, RUNG,
        /** Without ringing. */
        GONE
    }

    public static final Type<BellPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "bell"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BellPayload> STREAM_CODEC = StreamCodec.of(
        (out, bell) -> {
            out.writeVarInt(bell.caster);
            out.writeEnum(bell.state);
            out.writeFloat(bell.filled);
            out.writeVec3(bell.way);
            out.writeFloat(bell.reach);
        },
        in -> new BellPayload(in.readVarInt(), in.readEnum(State.class), in.readFloat(), in.readVec3(), in.readFloat()));

    @Override
    public Type<BellPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(BellPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> BellsOfQi.show(payload));
        }
    }
}
