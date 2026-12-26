package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.mastery.MasteryNews;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: something new in the mastery of a style.
 *
 * @param about the deed that gave the points, or the level
 * @param count the points, or how far a trial is, out of {@code most}
 */
public record MasteryNewsPayload(News news, String style, String about, int count, int most) implements CustomPacketPayload {
    public enum News { GAIN, LEVEL, OPENED, TRIAL }

    public static final Type<MasteryNewsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "mastery_news"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MasteryNewsPayload> STREAM_CODEC = StreamCodec.composite(
        NeoForgeStreamCodecs.enumCodec(News.class), MasteryNewsPayload::news, ByteBufCodecs.STRING_UTF8, MasteryNewsPayload::style, ByteBufCodecs.STRING_UTF8, MasteryNewsPayload::about,
        ByteBufCodecs.VAR_INT, MasteryNewsPayload::count, ByteBufCodecs.VAR_INT, MasteryNewsPayload::most, MasteryNewsPayload::new);

    @Override
    public Type<MasteryNewsPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(MasteryNewsPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> MasteryNews.hear(payload));
        }
    }
}
