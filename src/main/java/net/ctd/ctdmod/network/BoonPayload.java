package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.BoonLights;
import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: what a technique left on someone. @param ticks it still lasts, 0 when it ends @param charge how much it has gathered */
public record BoonPayload(int entity, String boon, int ticks, int charge) implements CustomPacketPayload {
    public static final Type<BoonPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "boon"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BoonPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, BoonPayload::entity, ByteBufCodecs.STRING_UTF8, BoonPayload::boon, ByteBufCodecs.VAR_INT, BoonPayload::ticks,
        ByteBufCodecs.VAR_INT, BoonPayload::charge, BoonPayload::new);

    @Override
    public Type<BoonPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(BoonPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                BoonLights.show(context.player().level().getEntity(payload.entity()), payload.boon(), payload.ticks(), payload.charge());
                Fighter own = payload.entity() == context.player().getId() ? Fighter.of(context.player()) : null;
                if (own != null && own.boon() != null && own.boon().key().equals(payload.boon())) {
                    own.boon().told(own, payload.charge());
                }
            });
        }
    }
}
