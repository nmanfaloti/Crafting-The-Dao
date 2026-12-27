package net.ctd.ctdmod.network;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: puts a skill in a slot of a set, or empties it. */
public record EquipSkillPayload(int set, int slot, Optional<ResourceLocation> skill) implements CustomPacketPayload {
    public static final Type<EquipSkillPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "equip_skill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EquipSkillPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, EquipSkillPayload::set,
        ByteBufCodecs.VAR_INT, EquipSkillPayload::slot,
        ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), EquipSkillPayload::skill,
        EquipSkillPayload::new);

    @Override
    public Type<EquipSkillPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(EquipSkillPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    SkillKnowledge.set(player, SkillKnowledge.of(player).equip(payload.set(), payload.slot(), payload.skill()));
                }
            });
        }
    }
}
