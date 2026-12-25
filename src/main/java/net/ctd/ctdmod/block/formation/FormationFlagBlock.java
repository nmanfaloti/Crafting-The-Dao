package net.ctd.ctdmod.block.formation;

import javax.annotation.Nullable;

import net.ctd.ctdmod.block.CTDBaseBlock;
import net.ctd.ctdmod.blockentity.formation.FormationFlagEntity;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.formation.breach.FormationBreach;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Marks a corner of a formation, see {@link net.ctd.ctdmod.formation.FormationShape}. */
public class FormationFlagBlock extends CTDBaseBlock implements EntityBlock {
    /** Whether the flag belongs to a running formation. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final VoxelShape SHAPE = Shapes.or(Block.box(4, 0, 4, 12, 3, 12), Block.box(6, 3, 6, 10, 16, 10));

    public FormationFlagBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    // STATE

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Creatures walk around it: the game would let them try to go through what is not a full block. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** All of it is drawn by its renderer, as it fades while its formation runs. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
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
        return CTDBlockEntities.FORMATION_FLAG.get().create(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (!level.isClientSide() || type != CTDBlockEntities.FORMATION_FLAG.get()) {
            return null;
        }
        return (lvl, pos, st, blockEntity) -> ((FormationFlagEntity) blockEntity).clientTick();
    }
}
