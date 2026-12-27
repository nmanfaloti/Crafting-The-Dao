package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: an art of Qi under way found whom one of its strikes is for.
 *
 * @param art   which one, as {@link ArtPayload} told
 * @param which call of its score
 * @param prey  where they are
 */
public record ArtAimPayload(int art, int which, Vec3 prey) implements CustomPacketPayload {
    public static final Type<ArtAimPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "art_aim"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArtAimPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeVarInt(told.art);
        buf.writeVarInt(told.which);
        buf.writeVec3(told.prey);
    }, buf -> new ArtAimPayload(buf.readVarInt(), buf.readVarInt(), buf.readVec3()));

    @Override
    public Type<ArtAimPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ArtAimPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ArtScene.aim(payload));
        }
    }
}
