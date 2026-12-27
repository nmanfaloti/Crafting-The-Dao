package net.ctd.ctdmod.block.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The banner of the demonic cult: one block that draws a cloth many blocks high. On a wall it is the middle of the bar the
 * cloth hangs from; on a mast it is the foot of the mast. Placed while sneaking, it is the great one.
 */
public class CultBannerBlock extends DecorBlock implements EntityBlock {
    public static final EnumProperty<Mount> MOUNT = EnumProperty.create("mount", Mount.class);
    public static final EnumProperty<Size> SIZE = EnumProperty.create("size", Size.class);
    private static final VoxelShape FOOT = Block.box(4, 0, 4, 12, 16, 12);

    public enum Mount implements StringRepresentable {
        WALL("wall"),
        MAST("mast");

        private final String name;

        Mount(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public enum Size implements StringRepresentable {
        MEDIUM("medium", 48, 96, 122),
        GREAT("great", 80, 176, 218);

        private final String name;
        /** The cloth, and the height it hangs from on a mast, in sixteenths of a block; tools/decor/demonic_cult_blocks.py draws the same. */
        public final int width;
        public final int height;
        public final int onMast;

        Size(String name, int width, int height, int onMast) {
            this.name = name;
            this.width = width;
            this.height = height;
            this.onMast = onMast;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public CultBannerBlock(Properties properties) {
        super(properties, Ambience.NONE, new double[] {0, 2, 0, 16, 16, 7});
        registerDefaultState(defaultBlockState().setValue(MOUNT, Mount.WALL).setValue(SIZE, Size.MEDIUM));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MOUNT, SIZE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        boolean wall = side.getAxis().isHorizontal();
        BlockState state = wall ? defaultBlockState().setValue(FACING, side) : super.getStateForPlacement(context).setValue(MOUNT, Mount.MAST);
        return state.setValue(SIZE, context.isSecondaryUseActive() ? Size.GREAT : Size.MEDIUM);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(MOUNT) == Mount.MAST ? FOOT : super.getShape(state, level, pos, context);
    }

    /** A mast goes far above its chunk section, which is not drawn when the foot is out of sight: the renderer draws it. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(MOUNT) == Mount.MAST ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CultBannerEntity(pos, state);
    }
}
