package net.ctd.ctdmod.village.murim.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Moves and sounds under a blow, and teaches nothing.
 *
 * @param pivot  what it swings around, in blocks from its foot
 * @param angle  of the first swing, in degrees
 * @param framed only a part of it swings, back and forth in a frame that stays still
 */
public record Struck(SoundEvent sound, float volume, float pitch, double pivot, float angle, boolean framed) implements Role {
    /** What the server tells the clients; the push goes with it. */
    static final int BLOW = 1;

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide) {
            struck(state, level, pos, player.getDirection());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void struck(BlockState state, Level level, BlockPos pos, Direction push) {
        Direction front = state.getValue(FurnitureBlock.FACING);
        Direction swing = !framed || push.getAxis() == front.getAxis() ? push : front.getOpposite();
        level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
        level.blockEvent(pos, state.getBlock(), BLOW, swing.get2DDataValue());
    }

    @Override
    public BlockEntity entity(BlockPos pos, BlockState state) {
        return new StruckEntity(pos, state);
    }
}
