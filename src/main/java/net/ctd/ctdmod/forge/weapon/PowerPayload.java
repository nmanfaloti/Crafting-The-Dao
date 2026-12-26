package net.ctd.ctdmod.forge.weapon;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.WeaponClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: an entity starts a power, then ({@code struck}) the place and direction where it lands. */
public record PowerPayload(int entity, int code, boolean struck, Vec3 pos, float yaw) implements CustomPacketPayload {
    public static final Type<PowerPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "weapon_power"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PowerPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.entity);
        buf.writeVarInt(p.code);
        buf.writeBoolean(p.struck);
        buf.writeVec3(p.pos);
        buf.writeFloat(p.yaw);
    }, buf -> new PowerPayload(buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readVec3(), buf.readFloat()));

    @Override
    public Type<PowerPayload> type() {
        return TYPE;
    }

    public static void handle(PowerPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> WeaponClient.onPower(payload));
    }
}
