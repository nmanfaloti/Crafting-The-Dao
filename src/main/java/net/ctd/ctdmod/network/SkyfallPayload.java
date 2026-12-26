package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.MoonFall;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: something was shot at the sky and will fall. Told again when it does not follow anyone any more.
 *
 * @param target whom it follows until then, or {@link #NOBODY}
 * @param left   ticks before the fall, and {@code locks} how many of them it does not follow anyone
 * @param radius of the column, {@code rain} of the rain around it, in blocks
 * @param rains  ticks of rain
 * @param column which one of those that fall at once, {@code aside} how far from the one in the middle
 */
public record SkyfallPayload(int shooter, int target, Vec3 place, int left, int locks, float radius, float rain, int rains, int column, Vec3 aside) implements CustomPacketPayload {
    public static final int NOBODY = -1;
    public static final Type<SkyfallPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "skyfall"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SkyfallPayload> STREAM_CODEC = StreamCodec.of((buf, fall) -> {
        buf.writeVarInt(fall.shooter);
        buf.writeInt(fall.target);
        buf.writeVec3(fall.place);
        buf.writeVarInt(fall.left);
        buf.writeVarInt(fall.locks);
        buf.writeFloat(fall.radius);
        buf.writeFloat(fall.rain);
        buf.writeVarInt(fall.rains);
        buf.writeVarInt(fall.column);
        buf.writeVec3(fall.aside);
    }, buf -> new SkyfallPayload(buf.readVarInt(), buf.readInt(), buf.readVec3(), buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readVec3()));

    @Override
    public Type<SkyfallPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SkyfallPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> MoonFall.tell(context.player().level(), payload));
        }
    }
}
