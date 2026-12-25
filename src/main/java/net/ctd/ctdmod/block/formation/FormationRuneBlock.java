package net.ctd.ctdmod.block.formation;

import javax.annotation.Nullable;

import net.ctd.ctdmod.block.CTDBaseBlock;
import net.ctd.ctdmod.blockentity.formation.AnimatedRune;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.breach.FormationBreach;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Rune drawn on the ground, marking a corner of a formation. It goes away as soon as anything touches it: a hit,
 * water, an explosion or the loss of its floor. Walking over it is harmless. While its formation runs, the
 * {@link FormationGuard} protects it from all this.
 */
public class FormationRuneBlock extends CTDBaseBlock implements EntityBlock {
    /** Whether the rune belongs to a running formation. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Whether it gives no light while lit, as it would show where it is. */
    public static final BooleanProperty DIM = BooleanProperty.create("dim");

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public FormationRuneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(DIM, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, DIM);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // FLOOR

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos floor = pos.below();
        return level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos)
                && !FormationGuard.isProtected(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /** A bucket cannot be emptied on a rune of a running formation. */
    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) {
        return !state.getValue(LIT) && super.canBeReplaced(state, fluid);
    }

    /** An enemy can look there for the weak point of a running formation. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        return FormationBreach.useCorner(level, pos, player);
    }

    // BLOCK ENTITY

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CTDBlockEntities.FORMATION_RUNE.get().create(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() ? (lvl, pos, st, blockEntity) -> ((AnimatedRune) blockEntity).clientTick() : null;
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int value) {
        BlockEntity rune = level.getBlockEntity(pos);
        return rune != null && rune.triggerEvent(id, value);
    }
}
