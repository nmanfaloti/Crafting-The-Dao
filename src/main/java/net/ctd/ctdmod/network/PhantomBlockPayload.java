package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.phantom.PhantomPlacing;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Client to server: the owner of a Phantom Wall puts one of its blocks, or removes it.
 *
 * @param core  centre of the formation
 * @param state how the block stands, or air to remove it
 */
public record PhantomBlockPayload(BlockPos core, BlockPos pos, BlockState state) implements CustomPacketPayload {
    public static final Type<PhantomBlockPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "phantom_block"));

    public static final StreamCodec<ByteBuf, PhantomBlockPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PhantomBlockPayload::core,
            BlockPos.STREAM_CODEC, PhantomBlockPayload::pos,
            ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY), PhantomBlockPayload::state,
            PhantomBlockPayload::new);

    void handle(Player sender) {
        if (sender instanceof ServerPlayer player && player.level().isLoaded(core)) {
            FormationCenter.runnerAt(player.level(), core)
                    .ifPresent(formation -> PhantomPlacing.set(formation, player, pos, state));
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
