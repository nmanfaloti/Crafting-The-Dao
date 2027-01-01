package net.ctd.ctdmod.village.murim.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A block of which a part swings in the wind when a player is near. From afar it is a block like any other. */
public interface Swaying extends EntityBlock {
    /** The model of the part that swings, in models/block/murim, or null if nothing does in this state. */
    @Nullable
    String swinging(BlockState state);

    /** The model of the part that does not move, or null. */
    @Nullable
    default String still(BlockState state) {
        return null;
    }

    /** Degrees both models are turned by, clockwise seen from above: the same as in the blockstate file. */
    default float turn(BlockState state) {
        return 0;
    }

    /** Where it hangs from, in blocks. */
    double pivot();

    @Nullable
    @Override
    default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return swinging(state) == null ? null : new SwayingEntity(pos, state);
    }
}
