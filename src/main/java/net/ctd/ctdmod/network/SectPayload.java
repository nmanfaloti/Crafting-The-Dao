package net.ctd.ctdmod.network;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.sect.SectGroup;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 
 * Server to client: all the formations of the player and their groups.
 *
 * @param guests how many guests they have
 * @param notice why what they asked was not done, if it was not
 */
public record SectPayload(List<SectLine> lines, List<SectGroup> groups, int guests,
        Optional<Component> notice) implements CustomPacketPayload {
    public static final Type<SectPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SectPayload> STREAM_CODEC = StreamCodec.composite(
            SectLine.STREAM_CODEC.apply(ByteBufCodecs.list()), SectPayload::lines,
            SectGroup.STREAM_CODEC.apply(ByteBufCodecs.list()), SectPayload::groups,
            ByteBufCodecs.VAR_INT, SectPayload::guests,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, SectPayload::notice,
            SectPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
