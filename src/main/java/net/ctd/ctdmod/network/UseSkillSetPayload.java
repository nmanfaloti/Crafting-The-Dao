package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: takes another set of skills at hand. */
public record UseSkillSetPayload(int set) implements CustomPacketPayload {
    public static final Type<UseSkillSetPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "use_skill_set"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UseSkillSetPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, UseSkillSetPayload::set, UseSkillSetPayload::new);

    @Override
    public Type<UseSkillSetPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(UseSkillSetPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && !SkillCaster.of(player).changeSet(payload.set())) {
                    // their own client changed it already
                    SkillKnowledge.sync(player);
                }
            });
        }
    }
}
