package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.SlashMark;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: a blade has just cut someone. @param strong whether the blow was one of the great ones */
public record SlashMarkPayload(int target, boolean strong) implements CustomPacketPayload {
    public static final Type<SlashMarkPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "slash_mark"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SlashMarkPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, SlashMarkPayload::target, ByteBufCodecs.BOOL, SlashMarkPayload::strong, SlashMarkPayload::new);

    @Override
    public Type<SlashMarkPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SlashMarkPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> SlashMark.show(context.player().level().getEntity(payload.target()), payload.strong()));
        }
    }
}
