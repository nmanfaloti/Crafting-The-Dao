package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.garden.HerbEffect;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Something to see about herbs.
 *
 * @param body on whom, or {@link #NOBODY}
 * @param at   where: the foot of the plant or of the body, or the top of the soil
 * @param from where it comes from
 */
public record HerbEffectPayload(Kind kind, int body, Vec3 at, Vec3 from, int rgb) implements CustomPacketPayload {
    public static final int NOBODY = -1;
    public static final Type<HerbEffectPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "herb_effect"));
    public static final StreamCodec<FriendlyByteBuf, HerbEffectPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeEnum(told.kind);
        buf.writeVarInt(told.body);
        buf.writeVec3(told.at);
        buf.writeVec3(told.from);
        buf.writeInt(told.rgb);
    }, buf -> new HerbEffectPayload(buf.readEnum(Kind.class), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readInt()));

    /** The number is how many ticks it lasts. */
    public enum Kind {
        /** An herb reaches a new stage. */
        GROWN(30),
        /** The last one. */
        ANCESTRAL(70),
        /** A sapling becomes a tree. */
        TREE(80),
        /** Cut with jade: its Qi stays whole. */
        CUT(16),
        /** Cut with anything else: its Qi leaks. */
        SOILED(30),
        /** The Qi of a vein runs to a soil. */
        FLOW(44),
        /** A crystal melts into a soil. */
        FILLED(34),
        /** Two herbs give a third one. */
        CROSSED(64),
        DRUNK(56),
        LAID(40),
        /** A coated weapon strikes. */
        VENOM(16),
        /** A rare herb changes a body. */
        AWAKENED(120);

        private final int ticks;

        Kind(int ticks) {
            this.ticks = ticks;
        }

        public int ticks() {
            return ticks;
        }
    }

    @Override
    public Type<HerbEffectPayload> type() {
        return TYPE;
    }

    /** On the client. */
    static void handle(HerbEffectPayload told, IPayloadContext context) {
        context.enqueueWork(() -> HerbEffect.play(told));
    }
}
