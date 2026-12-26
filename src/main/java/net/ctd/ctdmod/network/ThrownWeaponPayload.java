package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.ThrownWeapon;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: the weapon of someone flies from their hand to a place and comes back. @param out ticks to go, and {@code back} to come back */
public record ThrownWeaponPayload(int entity, Vec3 start, Vec3 end, int out, int back) implements CustomPacketPayload {
    public static final Type<ThrownWeaponPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "thrown_weapon"));

    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> PLACE = StreamCodec.of(RegistryFriendlyByteBuf::writeVec3, RegistryFriendlyByteBuf::readVec3);

    public static final StreamCodec<RegistryFriendlyByteBuf, ThrownWeaponPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ThrownWeaponPayload::entity, PLACE, ThrownWeaponPayload::start, PLACE, ThrownWeaponPayload::end,
        ByteBufCodecs.VAR_INT, ThrownWeaponPayload::out, ByteBufCodecs.VAR_INT, ThrownWeaponPayload::back, ThrownWeaponPayload::new);

    @Override
    public Type<ThrownWeaponPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ThrownWeaponPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ThrownWeapon.launch(context.player().level(), payload));
        }
    }
}
