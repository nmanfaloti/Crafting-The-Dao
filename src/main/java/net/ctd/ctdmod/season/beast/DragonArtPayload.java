package net.ctd.ctdmod.season.beast;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.season.beast.DragonArtEffect;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The Azure Dragon does something that is seen.
 *
 * @param dragon its number
 * @param from   on the ground: where it starts
 * @param to     on the ground: where it ends, or towards what
 * @param before ticks until it happens
 * @param lasts  ticks it takes then
 */
public record DragonArtPayload(Art art, int dragon, Vec3 from, Vec3 to, int before, int lasts) implements CustomPacketPayload {
    public enum Art {
        DIVE, ROOTS, BREATH, BLESSING, DEFEAT
    }

    public static final Type<DragonArtPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "dragon_art"));
    public static final StreamCodec<FriendlyByteBuf, DragonArtPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeEnum(told.art);
        buf.writeVarInt(told.dragon);
        buf.writeVec3(told.from);
        buf.writeVec3(told.to);
        buf.writeVarInt(told.before);
        buf.writeVarInt(told.lasts);
    }, buf -> new DragonArtPayload(buf.readEnum(Art.class), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<DragonArtPayload> type() {
        return TYPE;
    }

    public static void handle(DragonArtPayload told, IPayloadContext context) {
        context.enqueueWork(() -> DragonArtEffect.play(told));
    }
}
