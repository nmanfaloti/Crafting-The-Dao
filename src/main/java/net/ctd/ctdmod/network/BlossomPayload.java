package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.BlossomCut;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: petals that were someone go through whom they strike. @param from where they come from @param heart where they strike @param last whether it is the end of it */
public record BlossomPayload(int entity, Vec3 from, Vec3 heart, boolean last) implements CustomPacketPayload {
    public static final Type<BlossomPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "blossom"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BlossomPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeVarInt(told.entity);
        buf.writeVec3(told.from);
        buf.writeVec3(told.heart);
        buf.writeBoolean(told.last);
    }, buf -> new BlossomPayload(buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readBoolean()));

    @Override
    public Type<BlossomPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(BlossomPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> BlossomCut.show(payload));
        }
    }
}
