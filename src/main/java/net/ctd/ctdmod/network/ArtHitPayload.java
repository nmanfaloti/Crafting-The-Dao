package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: an art of Qi reaches someone. */
public record ArtHitPayload(Vec3 where, ArtColor color) implements CustomPacketPayload {
    public static final Type<ArtHitPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "art_hit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArtHitPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeVec3(told.where);
        ArtColor.STREAM_CODEC.encode(buf, told.color);
    }, buf -> new ArtHitPayload(buf.readVec3(), ArtColor.STREAM_CODEC.decode(buf)));

    @Override
    public Type<ArtHitPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ArtHitPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ArtScene.hit(payload));
        }
    }
}
