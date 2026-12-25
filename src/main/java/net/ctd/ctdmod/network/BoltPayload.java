package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.effect.FormationBolt;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Server to client: a small violet lightning falls on a place, see {@link FormationBolt}. */
public record BoltPayload(Vec3 place) implements CustomPacketPayload {
    public static final Type<BoltPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "bolt"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BoltPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeVec3(payload.place()), buffer -> new BoltPayload(buffer.readVec3()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
