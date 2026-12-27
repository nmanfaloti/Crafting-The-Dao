package net.ctd.ctdmod.forge.weapon;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.DomainClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: a domain answers a blow of its owner, on this target. */
public record DomainStrikePayload(int target, int code) implements CustomPacketPayload {
    public static final Type<DomainStrikePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "weapon_domain_strike"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DomainStrikePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.target).writeVarInt(p.code), buf -> new DomainStrikePayload(buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<DomainStrikePayload> type() {
        return TYPE;
    }

    public static void handle(DomainStrikePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> DomainClient.onStrike(payload));
    }
}
