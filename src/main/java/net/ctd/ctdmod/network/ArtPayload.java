package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.ctd.ctdmod.skill.art.ArtShape;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: an art of Qi leaves. They find by themselves all that it will do.
 *
 * @param id    by what {@link ArtAimPayload} names it
 * @param place the one it is aimed at
 */
public record ArtPayload(int id, int author, String look, ScoreShape shape, Vec3 origin, Vec3 heading, Vec3 place, long seed, ArtColor color) implements CustomPacketPayload {
    public static final Type<ArtPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "art"));
    private static final StreamCodec<io.netty.buffer.ByteBuf, ArtShape> SHAPE = ByteBufCodecs.fromCodec(ArtShape.CODEC);
    public static final StreamCodec<RegistryFriendlyByteBuf, ArtPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeVarInt(told.id);
        buf.writeVarInt(told.author);
        buf.writeUtf(told.look);
        SHAPE.encode(buf, told.shape);
        buf.writeVec3(told.origin);
        buf.writeVec3(told.heading);
        buf.writeVec3(told.place);
        buf.writeLong(told.seed);
        ArtColor.STREAM_CODEC.encode(buf, told.color);
    }, buf -> new ArtPayload(buf.readVarInt(), buf.readVarInt(), buf.readUtf(), (ScoreShape) SHAPE.decode(buf), buf.readVec3(), buf.readVec3(), buf.readVec3(), buf.readLong(), ArtColor.STREAM_CODEC.decode(buf)));

    @Override
    public Type<ArtPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ArtPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ArtScene.open(context.player().level(), payload));
        }
    }
}
