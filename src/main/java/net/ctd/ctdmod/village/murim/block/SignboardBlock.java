package net.ctd.ctdmod.village.murim.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The sign of a shop: its character flat on the wall or, placed while sneaking, its drawing at the end of a bracket. */
public class SignboardBlock extends HorizontalDirectionalBlock implements Swaying {
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;

    private final MapCodec<SignboardBlock> codec;
    private final String name;

    /** name: of its models. */
    public SignboardBlock(String name, Properties properties) {
        super(properties);
        this.name = name;
        this.codec = simpleCodec(p -> new SignboardBlock(name, p));
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HANGING, false));
    }

    @Override
    protected MapCodec<SignboardBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HANGING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace() : context.getHorizontalDirection().getOpposite();
        BlockState state = defaultBlockState().setValue(FACING, side).setValue(HANGING, context.isSecondaryUseActive());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.relative(state.getValue(FACING).getOpposite())).isSolid();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (state.getValue(HANGING)) {
            return facing.getAxis() == Direction.Axis.X ? box(0, 0, 7, 16, 16, 9) : box(7, 0, 0, 9, 16, 16);
        }
        return switch (facing) {
            case EAST -> box(0, 0, 0, 2, 16, 16);
            case WEST -> box(14, 0, 0, 16, 16, 16);
            case SOUTH -> box(0, 0, 0, 16, 16, 2);
            default -> box(0, 0, 14, 16, 16, 16);
        };
    }

    @Override
    public String swinging(BlockState state) {
        return state.getValue(HANGING) ? name + "_board" : null;
    }

    @Override
    public String still(BlockState state) {
        return "sign_bracket";
    }

    @Override
    public float turn(BlockState state) {
        return state.getValue(FACING).toYRot() + 90;
    }

    @Override
    public double pivot() {
        return 13 / 16.0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.ctdmod.murim_sign").withStyle(ChatFormatting.GRAY));
    }

    /** The game takes what is not a full block for a way through. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
