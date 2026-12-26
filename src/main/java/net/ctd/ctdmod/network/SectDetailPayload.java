package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.sect.SectDetail;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: more about the formation chosen in the list of the formations of the player. */
public record SectDetailPayload(GlobalPos core, SectDetail detail) implements CustomPacketPayload {
    public static final Type<SectDetailPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect_detail"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SectDetailPayload> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, SectDetailPayload::core,
            SectDetail.STREAM_CODEC, SectDetailPayload::detail,
            SectDetailPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
