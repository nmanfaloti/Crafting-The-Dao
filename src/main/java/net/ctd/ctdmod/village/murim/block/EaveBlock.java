package net.ctd.ctdmod.village.murim.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The edge of a roof, half a block high. It turns the corners as stairs do, and an outer corner curls up. */
public class EaveBlock extends StairBlock {
    public EaveBlock(BlockState base, Properties properties) {
        super(base, properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == Half.TOP ? TOP_AABB : BOTTOM_AABB;
    }
}
