package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.fusion.FormationFusion;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Server to client: the power of two merged formations does something.
 *
 * @param core    centre of one of them, always the same
 * @param act     {@link #START}, {@link #END} when it stops before its end, or a larger number that its power knows
 * @param subject network id of who it shows, or {@link #NOBODY}
 */
public record FusionScenePayload(BlockPos core, ResourceKey<FormationFusion> fusion, Vec3 place, int act,
        int subject) implements CustomPacketPayload {
    public static final int END = 0;
    public static final int START = 1;
    public static final int NOBODY = -1;
    public static final Type<FusionScenePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "fusion_scene"));
    private static final StreamCodec<ByteBuf, Vec3> PLACE = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final StreamCodec<ByteBuf, FusionScenePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FusionScenePayload::core,
            ResourceKey.streamCodec(CTDRegistries.FORMATION_FUSION), FusionScenePayload::fusion,
            PLACE, FusionScenePayload::place,
            ByteBufCodecs.VAR_INT, FusionScenePayload::act,
            ByteBufCodecs.VAR_INT, FusionScenePayload::subject,
            FusionScenePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
