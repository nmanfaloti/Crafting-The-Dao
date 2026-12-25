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

/**
 * Server to client: a sword of a formation leaves for an enemy.
 *
 * @param center      centre of the formation
 * @param target      network id of the enemy
 * @param flightTicks time until it hits
 */
public record SwordStrikePayload(BlockPos center, int sword, int target, int flightTicks)
        implements CustomPacketPayload, PlacedPayload {
    public static final Type<SwordStrikePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sword_strike"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwordStrikePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SwordStrikePayload::center,
            ByteBufCodecs.VAR_INT, SwordStrikePayload::sword,
            ByteBufCodecs.VAR_INT, SwordStrikePayload::target,
            ByteBufCodecs.VAR_INT, SwordStrikePayload::flightTicks,
            SwordStrikePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(Player player) {
        if (player.level().isLoaded(center) && player.level().getBlockEntity(center) instanceof FormationCenter found) {
            found.formationAnimation().swords().launch(sword, target, flightTicks);
        }
    }
}
