package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.MoultBlowLight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: someone out of their skin has struck a back. @param way where the palm goes, of length 1 */
public record MoultBlowPayload(Vec3 at, Vec3 way) implements CustomPacketPayload {
    public static final Type<MoultBlowPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "moult_blow"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MoultBlowPayload> STREAM_CODEC = StreamCodec.of(
        (out, blow) -> {
            out.writeVec3(blow.at);
            out.writeVec3(blow.way);
        },
        in -> new MoultBlowPayload(in.readVec3(), in.readVec3()));

    @Override
    public Type<MoultBlowPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(MoultBlowPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> MoultBlowLight.show(payload));
        }
    }
}
