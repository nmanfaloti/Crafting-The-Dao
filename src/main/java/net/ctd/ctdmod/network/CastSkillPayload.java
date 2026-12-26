package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.SkillCaster;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: the player casts the skill of a slot.
 *
 * @param way where they want to go, in degrees to the right of where they look
 */
public record CastSkillPayload(int slot, float way) implements CustomPacketPayload {
    public static final Type<CastSkillPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "cast_skill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CastSkillPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, CastSkillPayload::slot,
        ByteBufCodecs.FLOAT, CastSkillPayload::way, CastSkillPayload::new);

    @Override
    public Type<CastSkillPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(CastSkillPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && Float.isFinite(payload.way())) {
                    SkillCaster.of(player).ask(payload.slot(), payload.way());
                }
            });
        }
    }
}
