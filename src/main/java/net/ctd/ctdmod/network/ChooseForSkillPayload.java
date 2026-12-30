package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.skill.Skills;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the formation that a skill draws from now on. */
public record ChooseForSkillPayload(ResourceLocation skill, ResourceLocation choice) implements CustomPacketPayload {
    public static final Type<ChooseForSkillPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "choose_for_skill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChooseForSkillPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, ChooseForSkillPayload::skill, ResourceLocation.STREAM_CODEC, ChooseForSkillPayload::choice, ChooseForSkillPayload::new);

    @Override
    public Type<ChooseForSkillPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ChooseForSkillPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && SkillKnowledge.of(player).knows(payload.skill())
                        && !SkillCaster.of(player).isCasting()) {
                    Skills.get(player.registryAccess(), payload.skill()).map(Skill::effect)
                            .filter(effect -> effect.choices(player).contains(payload.choice())).ifPresent(effect -> effect.choose(player, payload.choice()));
                }
            });
        }
    }
}
