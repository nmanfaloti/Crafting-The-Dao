package net.ctd.ctdmod.forge.weapon;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.DomainClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client, again and again so that who comes late sees it too: a domain is open, for {@code age} ticks already. */
public record DomainPayload(int owner, int code, Vec3 centre, float yaw, int age) implements CustomPacketPayload {
    public static final Type<DomainPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "weapon_domain"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DomainPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.owner);
        buf.writeVarInt(p.code);
        buf.writeVec3(p.centre);
        buf.writeFloat(p.yaw);
        buf.writeVarInt(p.age);
    }, buf -> new DomainPayload(buf.readVarInt(), buf.readVarInt(), buf.readVec3(), buf.readFloat(), buf.readVarInt()));

    @Override
    public Type<DomainPayload> type() {
        return TYPE;
    }

    public static void handle(DomainPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> DomainClient.onDomain(payload));
    }
}
