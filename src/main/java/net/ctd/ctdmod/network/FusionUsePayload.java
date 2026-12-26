package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.fusion.FusionLink;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Client to server: the player clicked on what the power of two merged formations shows. That power checks it.
 *
 * @param core centre of one of them
 */
public record FusionUsePayload(BlockPos core) implements CustomPacketPayload {
    public static final Type<FusionUsePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "fusion_use"));

    public static final StreamCodec<ByteBuf, FusionUsePayload> STREAM_CODEC =
            BlockPos.STREAM_CODEC.map(FusionUsePayload::new, FusionUsePayload::core);

    void handle(Player sender) {
        if (sender instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()
                && player.level().isLoaded(core)) {
            FormationCenter.runnerAt(player.level(), core).ifPresent(formation ->
                    FusionLink.tell(formation, (power, level) -> power.onUsed(level, player)));
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
