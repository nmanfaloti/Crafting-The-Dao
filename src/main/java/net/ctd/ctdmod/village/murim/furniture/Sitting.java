package net.ctd.ctdmod.village.murim.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Someone can sit on it. height: of the seat, in sixteenths of a block. */
public record Sitting(double height) implements Role {
    private static final double BLOCK = 16;

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player) {
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        return level.isClientSide || Seat.sit(player, pos, height / BLOCK) ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }
}
