package net.ctd.ctdmod.village.murim.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The banner of a sect: one block that draws a cloth many blocks high. On a wall, it is the top of the cloth. On the ground, it
 * is the foot of the mast. Placed while sneaking, it is the great one.
 */
public class SectBannerBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final BooleanProperty MAST = BooleanProperty.create("mast");
    public static final BooleanProperty GREAT = BooleanProperty.create("great");
    private static final VoxelShape FOOT = Shapes.or(box(4, 0, 4, 12, 4, 12), box(6.5, 4, 6.5, 9.5, 16, 9.5));

    private final MapCodec<SectBannerBlock> codec;
    private final String sect;

    public SectBannerBlock(String sect, Properties properties) {
        super(properties);
        this.sect = sect;
        this.codec = simpleCodec(p -> new SectBannerBlock(sect, p));
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(MAST, false).setValue(GREAT, false));
    }

    /** The path of the id of the sect. */
    public String sect() {
        return sect;
    }

    @Override
    protected MapCodec<SectBannerBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MAST, GREAT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        boolean wall = side.getAxis().isHorizontal();
        return defaultBlockState().setValue(FACING, wall ? side : context.getHorizontalDirection().getOpposite()).setValue(MAST, !wall)
                .setValue(GREAT, context.isSecondaryUseActive());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(MAST) ? FOOT : switch (state.getValue(FACING)) {
            case EAST -> box(0, 0, 0, 3, 16, 16);
            case WEST -> box(13, 0, 0, 16, 16, 16);
            case SOUTH -> box(0, 0, 0, 16, 16, 3);
            default -> box(0, 0, 13, 16, 16, 16);
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(MAST) ? FOOT : Shapes.empty();
    }

    /** It goes far out of its chunk section, which is not drawn when it is out of sight: the renderer draws it all. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SectBannerEntity(pos, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.ctdmod.sect_banner").withStyle(ChatFormatting.GRAY));
    }

    /** The game takes what is not a full block for a way through. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return !state.getValue(MAST);
    }
}
