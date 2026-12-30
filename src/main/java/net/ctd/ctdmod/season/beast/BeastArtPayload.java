package net.ctd.ctdmod.season.beast;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.season.beast.BeastArtEffect;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A divine beast does something that is seen.
 *
 * @param beast  its number
 * @param from   on the ground: where it starts
 * @param to     on the ground: where it ends, or towards what
 * @param before ticks until it happens
 * @param lasts  ticks it takes then
 */
public record BeastArtPayload(DivineKind kind, Art art, int beast, Vec3 from, Vec3 to, int before, int lasts) implements CustomPacketPayload {
    public enum Art {
        DIVE, ROOTS, BREATH, FEATHER, WAVE, BURNING, REBIRTH, POUNCE, CLAWS, BLADE, BREAK, STOMP, SWEEP, TIDE, SHAKE, SNAP, BLESSING, DEFEAT
    }

    public static final Type<BeastArtPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "beast_art"));
    public static final StreamCodec<FriendlyByteBuf, BeastArtPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeEnum(told.kind);
        buf.writeEnum(told.art);
        buf.writeVarInt(told.beast);
        buf.writeVec3(told.from);
        buf.writeVec3(told.to);
        buf.writeVarInt(told.before);
        buf.writeVarInt(told.lasts);
    }, buf -> new BeastArtPayload(buf.readEnum(DivineKind.class), buf.readEnum(Art.class), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<BeastArtPayload> type() {
        return TYPE;
    }

    public static void handle(BeastArtPayload told, IPayloadContext context) {
        context.enqueueWork(() -> BeastArtEffect.play(told));
    }
}
