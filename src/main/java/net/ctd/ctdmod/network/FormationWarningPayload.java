package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationCenter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Server to client: something will hit a place of a formation.
 *
 * @param center centre of the formation
 * @param ticks  time until it hits
 */
public record FormationWarningPayload(BlockPos center, Vec3 place, int ticks)
        implements CustomPacketPayload, PlacedPayload {
    public static final Type<FormationWarningPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_warning"));

    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> PLACE_CODEC = StreamCodec.of(
            (buffer, place) -> buffer.writeVec3(place), buffer -> buffer.readVec3());

    public static final StreamCodec<RegistryFriendlyByteBuf, FormationWarningPayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, FormationWarningPayload::center,
                    PLACE_CODEC, FormationWarningPayload::place,
                    ByteBufCodecs.VAR_INT, FormationWarningPayload::ticks,
                    FormationWarningPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(Player player) {
        if (player.level().isLoaded(center) && player.level().getBlockEntity(center) instanceof FormationCenter found) {
            found.formationAnimation().warnings().add(place, ticks);
        }
    }
}
