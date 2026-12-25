package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.TemperFire;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: someone set their weapon on fire with this flame. */
public record WeaponTemperPayload(int entity, ResourceLocation flame, float power, int ticks) implements CustomPacketPayload {
    public static final Type<WeaponTemperPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "weapon_temper"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WeaponTemperPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, WeaponTemperPayload::entity, ResourceLocation.STREAM_CODEC, WeaponTemperPayload::flame,
        ByteBufCodecs.FLOAT, WeaponTemperPayload::power, ByteBufCodecs.VAR_INT, WeaponTemperPayload::ticks, WeaponTemperPayload::new);

    @Override
    public Type<WeaponTemperPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(WeaponTemperPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> TemperFire.light(context.player().level(), payload));
        }
    }
}
