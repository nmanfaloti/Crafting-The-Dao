package net.ctd.ctdmod.multiblock;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The boxes of a formed structure, cut into the shape of each block it goes through, so that the structure collides
 * like its model rather than like full invisible blocks. The shapes are made on first use and kept.
 */
public final class MultiblockShapes {
    private static final float PIXEL = 1 / 16f;
    private static final AABB UNIT = new AABB(0, 0, 0, 1, 1, 1);

    /** A box as {@code [minX, minY, minZ, maxX, maxY, maxZ]} in pixels (16 to a block), relative to the controller's corner. */
    public static final Codec<AABB> PIXEL_BOX_CODEC = Codec.INT.listOf(6, 6).xmap(
            v -> new AABB(v.get(0) * PIXEL, v.get(1) * PIXEL, v.get(2) * PIXEL, v.get(3) * PIXEL, v.get(4) * PIXEL, v.get(5) * PIXEL),
            box -> List.of(pixels(box.minX), pixels(box.minY), pixels(box.minZ), pixels(box.maxX), pixels(box.maxY), pixels(box.maxZ)));

    private final List<AABB> boxes;
    /** Concurrent: chunks are drawn from several threads, which all ask for shapes. */
    private final Map<BlockPos, VoxelShape> shapes = new ConcurrentHashMap<>();

    /** @param boxes in blocks, relative to the controller's corner */
    public MultiblockShapes(List<AABB> boxes) {
        this.boxes = boxes;
    }

    private static int pixels(double blocks) {
        return (int) Math.round(blocks / PIXEL);
    }

    /** The part of the boxes inside the block at {@code offset} from the controller, in that block's own coordinates. */
    public VoxelShape inBlock(BlockPos offset) {
        return shapes.computeIfAbsent(offset.immutable(), at -> cut(boxes, at));
    }

    /** Offsets of the blocks the boxes go through. */
    public Set<BlockPos> cells() {
        Set<BlockPos> cells = new HashSet<>();
        for (AABB box : boxes) {
            BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ),
                    Mth.ceil(box.maxX) - 1, Mth.ceil(box.maxY) - 1, Mth.ceil(box.maxZ) - 1)
                    .forEach(cell -> cells.add(cell.immutable()));
        }
        return cells;
    }

    /** Joins the parts of the boxes that are inside one block. */
    public static VoxelShape cut(List<AABB> boxes, BlockPos offset) {
        VoxelShape shape = Shapes.empty();
        for (AABB box : boxes) {
            AABB local = box.move(-offset.getX(), -offset.getY(), -offset.getZ());
            if (local.intersects(UNIT)) {
                shape = Shapes.joinUnoptimized(shape, Shapes.create(local.intersect(UNIT)), BooleanOp.OR);
            }
        }
        return shape;
    }
}
