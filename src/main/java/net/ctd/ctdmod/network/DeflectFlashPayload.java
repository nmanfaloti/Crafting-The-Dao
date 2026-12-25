package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.DeflectFlash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: a blow was deflected there. */
public record DeflectFlashPayload(Vec3 at) implements CustomPacketPayload {
    public static final Type<DeflectFlashPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "deflect_flash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DeflectFlashPayload> STREAM_CODEC =
        ByteBufCodecs.VECTOR3F.<RegistryFriendlyByteBuf>cast().map(at -> new DeflectFlashPayload(new Vec3(at)), payload -> payload.at().toVector3f());

    @Override
    public Type<DeflectFlashPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(DeflectFlashPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> DeflectFlash.show(payload.at()));
        }
    }
}
