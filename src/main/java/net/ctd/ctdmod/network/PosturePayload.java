package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: how firmly a fighter stands. @param broken ticks they stay broken for, or 0 if they are not */
public record PosturePayload(int entity, float posture, int broken) implements CustomPacketPayload {
    public static final Type<PosturePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "posture"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PosturePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, PosturePayload::entity, ByteBufCodecs.FLOAT, PosturePayload::posture, ByteBufCodecs.VAR_INT, PosturePayload::broken,
        PosturePayload::new);

    @Override
    public Type<PosturePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(PosturePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                Fighter fighter = Fighter.of(context.player().level().getEntity(payload.entity()));
                if (fighter == null) {
                    return;
                }
                fighter.posture().set(payload.posture());
                // the others are only looked at: a cue tells what they show
                if (payload.broken() > 0 && fighter.body() == context.player() && !fighter.isBroken()) {
                    fighter.breakFor(payload.broken());
                }
            });
        }
    }
}
