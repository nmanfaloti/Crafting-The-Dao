package net.ctd.ctdmod.village.murim.furniture;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What a piece of furniture is for. */
public interface Role {
    /** To look at. */
    Role DECOR = new Role() {
    };

    default InteractionResult use(BlockState state, Level level, BlockPos pos, Player player) {
        return InteractionResult.PASS;
    }

    /** On the server, when it is hit by hand or by an arrow. push: where the blow goes, horizontal. */
    default void struck(BlockState state, Level level, BlockPos pos, Direction push) {
    }

    /** What it keeps in the world, if it needs to. */
    @Nullable
    default BlockEntity entity(BlockPos pos, BlockState state) {
        return null;
    }
}
