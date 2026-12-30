package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.SleeveScene;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: what a sleeve that holds a sky just did to someone. @param other themself when it only opens @param stun ticks they stay stunned */
public record SleevePayload(int caster, Moment moment, int other, int stun) implements CustomPacketPayload {
    public enum Moment {
        /** To swallow, then to give back. */
        OPENS, OPENS_AGAIN,
        SWALLOWED, RESISTED, RELEASED
    }

    /** How far it is seen from, in blocks. */
    private static final double SEEN = 64;

    public static final Type<SleevePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sleeve"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SleevePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SleevePayload::caster, NeoForgeStreamCodecs.enumCodec(Moment.class), SleevePayload::moment,
            ByteBufCodecs.VAR_INT, SleevePayload::other, ByteBufCodecs.VAR_INT, SleevePayload::stun, SleevePayload::new);

    /** To all those who are near, the caster too. */
    public static void send(ServerPlayer caster, Moment moment, Entity other) {
        send(caster, moment, other, 0);
    }

    public static void send(ServerPlayer caster, Moment moment, Entity other, int stun) {
        CTDNetworking.sendNear(caster.serverLevel(), caster.position(), SEEN, new SleevePayload(caster.getId(), moment, other.getId(), stun));
    }

    @Override
    public Type<SleevePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SleevePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> SleeveScene.show(payload));
        }
    }
}
