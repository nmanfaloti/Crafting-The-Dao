package net.ctd.ctdmod.multiblock;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cuts the collision boxes of a formed structure into the shape of each of its blocks, so that
 * the structure collides like its model rather than like full invisible blocks.
 */
public final class MultiblockShapes {
    private static final AABB UNIT = new AABB(0, 0, 0, 1, 1, 1);

    private MultiblockShapes() {
    }

    /**
     * The part of the boxes inside the block at {@code offset} from the controller, in that
     * block's own coordinates. Empty when no box reaches the block.
     *
     * @param boxes in blocks, relative to the controller's corner
     */
    public static VoxelShape blockShape(List<AABB> boxes, BlockPos offset) {
        VoxelShape shape = Shapes.empty();
        for (AABB box : boxes) {
            AABB local = box.move(-offset.getX(), -offset.getY(), -offset.getZ());
            if (local.intersects(UNIT)) {
                shape = Shapes.joinUnoptimized(shape, Shapes.create(local.intersect(UNIT)), BooleanOp.OR);
            }
        }
        return shape.optimize();
    }
}
