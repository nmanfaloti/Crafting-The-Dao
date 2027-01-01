package net.ctd.ctdmod.village.murim.talk;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: what the player answers. @param page the one it was on */
public record AnswerPayload(int page, int number) implements CustomPacketPayload {
    public static final Type<AnswerPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "talk_answer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AnswerPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, AnswerPayload::page, ByteBufCodecs.VAR_INT, AnswerPayload::number, AnswerPayload::new);
    /** Instead of the number of an answer. */
    public static final int LEAVES = -1;

    @Override
    public Type<AnswerPayload> type() {
        return TYPE;
    }
}
