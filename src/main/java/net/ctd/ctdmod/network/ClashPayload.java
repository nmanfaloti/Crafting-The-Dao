package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.ClashAction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to the client of a player: how the clash they are in goes. @param age ticks since it began @param lead how far ahead they are */
public record ClashPayload(int opponent, int age, int lead, boolean over) implements CustomPacketPayload {
    public static final Type<ClashPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "clash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClashPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ClashPayload::opponent, ByteBufCodecs.VAR_INT, ClashPayload::age, ByteBufCodecs.INT, ClashPayload::lead, ByteBufCodecs.BOOL, ClashPayload::over,
        ClashPayload::new);

    @Override
    public Type<ClashPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ClashPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                Fighter fighter = Fighter.of(context.player());
                if (!(fighter.action() instanceof ClashAction) && !payload.over() && context.player().level().getEntity(payload.opponent()) instanceof LivingEntity opponent) {
                    fighter.begin(ClashAction.seen(opponent, payload.age()));
                }
                if (fighter.action() instanceof ClashAction clash) {
                    clash.setLead(payload.lead());
                    if (payload.over()) {
                        fighter.giveUp(clash);
                    }
                }
            });
        }
    }
}
