package net.ctd.ctdmod.season;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.season.FallingStar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: a star falls to the ground, {@link SeasonSettings#STAR_FALLS} ticks from now. */
public record FallingStarPayload(Vec3 from, Vec3 to) implements CustomPacketPayload {
    public static final Type<FallingStarPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "falling_star"));
    public static final StreamCodec<FriendlyByteBuf, FallingStarPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeVec3(told.from);
        buf.writeVec3(told.to);
    }, buf -> new FallingStarPayload(buf.readVec3(), buf.readVec3()));

    @Override
    public Type<FallingStarPayload> type() {
        return TYPE;
    }

    /** On the client. */
    public static void handle(FallingStarPayload told, IPayloadContext context) {
        context.enqueueWork(() -> FallingStar.play(told));
    }
}
