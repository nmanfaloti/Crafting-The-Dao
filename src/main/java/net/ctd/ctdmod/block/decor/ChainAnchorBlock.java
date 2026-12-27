package net.ctd.ctdmod.block.decor;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The iron jaws that hold the end of a giant chain, on a wall, a floor or a ceiling. Placed while sneaking, they are the colossal ones. */
public class ChainAnchorBlock extends DirectionalBlock {
    public static final EnumProperty<Size> SIZE = EnumProperty.create("size", Size.class);

    public enum Size implements StringRepresentable {
        GIANT("giant"),
        COLOSSAL("colossal");

        private final String name;

        Size(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public ChainAnchorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH).setValue(SIZE, Size.GIANT));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return simpleCodec(ChainAnchorBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIZE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace())
                .setValue(SIZE, context.isSecondaryUseActive() ? Size.COLOSSAL : Size.GIANT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> box(0, 0, 8, 16, 16, 16);
            case SOUTH -> box(0, 0, 0, 16, 16, 8);
            case WEST -> box(8, 0, 0, 16, 16, 16);
            case EAST -> box(0, 0, 0, 8, 16, 16);
            case UP -> box(0, 0, 0, 16, 8, 16);
            case DOWN -> box(0, 8, 0, 16, 16, 16);
        };
    }
}
