package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.SkillCaster;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Either way: the skill that the player holds goes on. They let its key go, or the server tells them that it cannot last. */
public record LetGoSkillPayload() implements CustomPacketPayload {
    public static final LetGoSkillPayload INSTANCE = new LetGoSkillPayload();

    public static final Type<LetGoSkillPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "let_go_skill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LetGoSkillPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<LetGoSkillPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(LetGoSkillPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> SkillCaster.of(context.player()).letGo());
        }
    }
}
