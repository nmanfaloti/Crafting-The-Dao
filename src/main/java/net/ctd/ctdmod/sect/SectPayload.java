package net.ctd.ctdmod.sect;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Les repères d'une secte : centre d'origine, centre dynamique, rayon du coeur et hauteur du sol sous le cercle. ring vide : tout cacher. */
public record SectPayload(BlockPos origin, float x, float y, float z, float radius, int[] ring) implements CustomPacketPayload {
    public static final int POINTS = 128;
    public static final Type<SectPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect_center"));
    private static final StreamCodec<RegistryFriendlyByteBuf, int[]> RING = StreamCodec.of((buf, ring) -> buf.writeVarIntArray(ring), buf -> buf.readVarIntArray(POINTS));
    public static final StreamCodec<RegistryFriendlyByteBuf, SectPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SectPayload::origin,
            ByteBufCodecs.FLOAT, SectPayload::x,
            ByteBufCodecs.FLOAT, SectPayload::y,
            ByteBufCodecs.FLOAT, SectPayload::z,
            ByteBufCodecs.FLOAT, SectPayload::radius,
            RING, SectPayload::ring,
            SectPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
