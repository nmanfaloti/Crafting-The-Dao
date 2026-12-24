package net.ctd.ctdmod.multiblock;

import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block entity that owns a multiblock structure (see {@link MultiblockState}). Its
 * {@link MultiblockPartEntity parts} report to it.
 */
public interface MultiblockController {
    /** A part of the formed structure was removed or replaced. */
    void onPartRemoved(BlockPos partPos);

    /** The structure this controller owns, or {@code null} if it is a single block. */
    @Nullable
    MultiblockState structure();

    /**
     * The shape of the formed structure inside the block at {@code offset} from this controller, or {@code null} when
     * every block keeps its own shape. It may change with the state of the controller.
     */
    @Nullable
    default VoxelShape formedShape(BlockPos offset) {
        return null;
    }

    /**
     * Offsets of the blocks the formed model goes through. Those that are empty get a {@link MultiblockFillerBlock},
     * so that the model collides there too; leave out the places that must stay free.
     */
    default Set<BlockPos> formedCells() {
        return Set.of();
    }
}
