package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the skills of the player. */
public record SyncSkillsPayload(PlayerSkills skills) implements CustomPacketPayload {
    public static final Type<SyncSkillsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sync_skills"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncSkillsPayload> STREAM_CODEC = StreamCodec.composite(
        PlayerSkills.STREAM_CODEC, SyncSkillsPayload::skills, SyncSkillsPayload::new);

    @Override
    public Type<SyncSkillsPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SyncSkillsPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> context.player().setData(CTDAttachments.SKILLS, payload.skills()));
        }
    }
}
