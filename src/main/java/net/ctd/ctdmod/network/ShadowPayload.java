package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.ShadowFigure;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: a blow leaves a shadow of whoever gave it. @param movement {@code <style>/<movement>} it is still in @param at where it stands @param yaw where it looks, in degrees */
public record ShadowPayload(int entity, int target, String movement, Vec3 at, float yaw) implements CustomPacketPayload {
    public static final Type<ShadowPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "shadow"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShadowPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ShadowPayload::entity, ByteBufCodecs.VAR_INT, ShadowPayload::target, ByteBufCodecs.STRING_UTF8, ShadowPayload::movement,
        ByteBufCodecs.fromCodec(Vec3.CODEC), ShadowPayload::at, ByteBufCodecs.FLOAT, ShadowPayload::yaw, ShadowPayload::new);

    @Override
    public Type<ShadowPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ShadowPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ShadowFigure.leave(context.player().level(), payload));
        }
    }
}
