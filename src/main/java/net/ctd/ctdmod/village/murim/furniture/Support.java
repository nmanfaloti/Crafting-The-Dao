package net.ctd.ctdmod.village.murim.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;

/** What a piece of furniture needs to stay in place. */
public enum Support {
    NONE,
    CEILING,
    WALL;

    /** The side it hangs from, or null. */
    @javax.annotation.Nullable
    Direction side(Direction front) {
        return switch (this) {
            case NONE -> null;
            case CEILING -> Direction.UP;
            case WALL -> front.getOpposite();
        };
    }

    boolean holds(LevelReader level, BlockPos pos, Direction front) {
        Direction side = side(front);
        return side == null || Block.canSupportCenter(level, pos.relative(side), side.getOpposite());
    }
}
