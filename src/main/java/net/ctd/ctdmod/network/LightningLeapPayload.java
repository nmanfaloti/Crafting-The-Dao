package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.LightningLeap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: someone leaps like lightning.
 *
 * @param image what stays where they were
 * @param ticks how long they are nowhere
 */
public record LightningLeapPayload(int caster, int image, Vec3 from, Vec3 to, int ticks) implements CustomPacketPayload {
    public static final Type<LightningLeapPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "lightning_leap"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LightningLeapPayload> STREAM_CODEC = StreamCodec.of(
        (out, leap) -> {
            out.writeVarInt(leap.caster);
            out.writeVarInt(leap.image);
            out.writeVec3(leap.from);
            out.writeVec3(leap.to);
            out.writeVarInt(leap.ticks);
        },
        in -> new LightningLeapPayload(in.readVarInt(), in.readVarInt(), in.readVec3(), in.readVec3(), in.readVarInt()));

    @Override
    public Type<LightningLeapPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(LightningLeapPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> LightningLeap.show(payload));
        }
    }
}
