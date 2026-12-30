package net.ctd.ctdmod.client.forge.weapon;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The block one would stand on there, whose pieces fly when something strikes it. @param top the place on it */
record Turf(Vec3 top, BlockPos block, BlockState state) {
    /** How far above and below the ground is looked for, in blocks. */
    private static final int OVER = 1;
    private static final int UNDER = 3;

    /** Nothing where there is no ground, or none that can be drawn. */
    @Nullable
    static Turf at(Level level, Vec3 at) {
        BlockPos column = BlockPos.containing(at);
        for (int dy = OVER; dy >= -UNDER; dy--) {
            BlockPos pos = column.above(dy);
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                return state.getRenderShape() == RenderShape.MODEL ? new Turf(new Vec3(at.x, pos.getY() + shape.max(Direction.Axis.Y), at.z), pos, state) : null;
            }
        }
        return null;
    }
}
