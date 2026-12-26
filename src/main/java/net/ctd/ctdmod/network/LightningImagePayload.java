package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.LightningBurst;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: an image of lightning is no more.
 *
 * @param at      where its feet were
 * @param striker who made it burst, or {@link #NOBODY} if it went away by itself
 * @param stun    ticks the lightning stays on them
 */
public record LightningImagePayload(Vec3 at, int striker, int stun) implements CustomPacketPayload {
    public static final int NOBODY = -1;

    public static final Type<LightningImagePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "lightning_image"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LightningImagePayload> STREAM_CODEC = StreamCodec.of(
        (out, image) -> {
            out.writeVec3(image.at);
            out.writeInt(image.striker);
            out.writeVarInt(image.stun);
        },
        in -> new LightningImagePayload(in.readVec3(), in.readInt(), in.readVarInt()));

    @Override
    public Type<LightningImagePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(LightningImagePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> LightningBurst.show(payload));
        }
    }
}
