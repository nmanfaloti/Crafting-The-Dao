package net.ctd.ctdmod.cuisine;

import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.cuisine.HeavenlyDish;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.ctd.ctdmod.network.CTDNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: a heavenly dish leaves its pot.
 *
 * @param at    the top of the broth
 * @param beast whose spirit rises from the steam, for a legendary dish
 * @param yaw   where it looks, in degrees
 */
public record HeavenlyDishPayload(Vec3 at, int rgb, Optional<GuardianKind> beast, float yaw) implements CustomPacketPayload {
    /** In blocks: it is meant to be seen from afar. */
    private static final double SEEN = 128;
    public static final Type<HeavenlyDishPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "heavenly_dish"));
    public static final StreamCodec<FriendlyByteBuf, HeavenlyDishPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeVec3(told.at);
        buf.writeInt(told.rgb);
        buf.writeOptional(told.beast, FriendlyByteBuf::writeEnum);
        buf.writeFloat(told.yaw);
    }, buf -> new HeavenlyDishPayload(buf.readVec3(), buf.readInt(), buf.readOptional(in -> in.readEnum(GuardianKind.class)), buf.readFloat()));

    static void show(ServerLevel level, Vec3 at, Dish dish, float yaw) {
        CTDNetworking.sendNear(level, at, SEEN, new HeavenlyDishPayload(at, dish.color(), dish.beast(), yaw));
    }

    @Override
    public Type<HeavenlyDishPayload> type() {
        return TYPE;
    }

    /** On the client. */
    public static void handle(HeavenlyDishPayload told, IPayloadContext context) {
        context.enqueueWork(() -> HeavenlyDish.play(told));
    }
}
