package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.combat.CombatCue;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: what the body of a fighter shows. */
public record CombatCuePayload(int entity, CombatCue cue) implements CustomPacketPayload {
    public static final Type<CombatCuePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "combat_cue"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CombatCuePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, CombatCuePayload::entity, CombatCue.STREAM_CODEC, CombatCuePayload::cue,
        CombatCuePayload::new);

    @Override
    public Type<CombatCuePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(CombatCuePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player().level().getEntity(payload.entity()) instanceof LivingEntity body) {
                    CombatAnimator.play(body, payload.cue());
                }
            });
        }
    }
}
