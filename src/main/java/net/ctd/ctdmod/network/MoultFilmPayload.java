package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.MoultFilm;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to the caster, and to nobody else: they wait for a blow. @param ticks for how long */
public record MoultFilmPayload(int ticks) implements CustomPacketPayload {
    public static final Type<MoultFilmPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "moult_film"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MoultFilmPayload> STREAM_CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, MoultFilmPayload::ticks, MoultFilmPayload::new);

    @Override
    public Type<MoultFilmPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(MoultFilmPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> MoultFilm.wrap(payload.ticks()));
        }
    }
}
