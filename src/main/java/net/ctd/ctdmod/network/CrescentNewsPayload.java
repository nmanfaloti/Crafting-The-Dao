package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.art.CrescentFlight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: what a crescent of Qi met, and where. */
public record CrescentNewsPayload(int id, Vec3 where, News news) implements CustomPacketPayload {
    public enum News {
        /** Someone was cut, or stopped its edge: it goes on. */
        CUT,
        /** A weapon turned it aside. */
        TURNED,
        /** A wall stopped it. */
        STOPPED,
        /** It went as far as it could. */
        FADED
    }

    public static final Type<CrescentNewsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "crescent_news"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CrescentNewsPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeVarInt(told.id);
        buf.writeVec3(told.where);
        buf.writeEnum(told.news);
    }, buf -> new CrescentNewsPayload(buf.readVarInt(), buf.readVec3(), buf.readEnum(News.class)));

    @Override
    public Type<CrescentNewsPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(CrescentNewsPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> CrescentFlight.hear(payload));
        }
    }
}
