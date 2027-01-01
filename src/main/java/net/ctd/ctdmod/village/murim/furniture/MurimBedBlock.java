package net.ctd.ctdmod.village.murim.furniture;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A bed like those of the game, drawn as a block: whole, from its foot. */
public class MurimBedBlock extends BedBlock {
    /** Of a bed of the game, in sixteenths of a block. */
    private static final double USUAL = 9;
    private static final double BLOCK = 16;

    private final double height;
    private final boolean canopy;
    private final VoxelShape shape;

    /** height: where one lies, in sixteenths of a block. canopy: it needs the blocks above. */
    public MurimBedBlock(double height, boolean canopy, DyeColor color, Properties properties) {
        super(color, properties);
        this.height = height;
        this.canopy = canopy;
        this.shape = box(0, 0, 0, BLOCK, height, BLOCK);
    }

    /** How much lower than in a bed of the game one lies, in blocks. */
    public double drop() {
        return (USUAL - height) / BLOCK;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null || !canopy) {
            return state;
        }
        BlockPos above = context.getClickedPos().above();
        boolean room = context.getLevel().getBlockState(above).canBeReplaced() && context.getLevel().getBlockState(above.relative(state.getValue(FACING))).canBeReplaced();
        return room ? state : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** That of the game only draws the bed. */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return null;
    }
}
