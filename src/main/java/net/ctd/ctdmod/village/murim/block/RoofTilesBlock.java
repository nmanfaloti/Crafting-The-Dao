package net.ctd.ctdmod.village.murim.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** A full block of tiles, which run along the way it faces. */
public class RoofTilesBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<RoofTilesBlock> CODEC = simpleCodec(RoofTilesBlock::new);

    public RoofTilesBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<RoofTilesBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }
}
