package net.ctd.ctdmod.season.seal;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.season.seal.SealEffect;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: something the seal does.
 *
 * @param who   number of the essence that gathers the others, or of who holds the seal
 * @param lasts ticks it takes
 */
public record SealPayload(Act act, DivineKind kind, int who, Vec3 at, int lasts) implements CustomPacketPayload {
    public enum Act {
        GATHERS, BORN, TURNS, REFUSES
    }

    public static final Type<SealPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "seasons_seal"));
    public static final StreamCodec<FriendlyByteBuf, SealPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeEnum(told.act);
        buf.writeEnum(told.kind);
        buf.writeVarInt(told.who);
        buf.writeVec3(told.at);
        buf.writeVarInt(told.lasts);
    }, buf -> new SealPayload(buf.readEnum(Act.class), buf.readEnum(DivineKind.class), buf.readVarInt(), buf.readVec3(), buf.readVarInt()));

    @Override
    public Type<SealPayload> type() {
        return TYPE;
    }

    /** On the client. */
    public static void handle(SealPayload told, IPayloadContext context) {
        context.enqueueWork(() -> SealEffect.play(told));
    }
}
