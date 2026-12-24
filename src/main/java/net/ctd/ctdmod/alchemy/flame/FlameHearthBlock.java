package net.ctd.ctdmod.alchemy.flame;

import java.util.Optional;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A brazier that stands under a cauldron and holds the flame of a player instead of a fire. Right-click with an empty hand sends
 * the flame or takes it back; right-click with the block of a {@link HearthCasing} covers it, without using the block
 * up, and doing it again bares it.
 * <p>
 * It is low enough to fit under the belly of a formed cauldron. A pot that is a single block sits higher: the
 * brazier then shows the {@link #SUPPORTS} that carry it.
 */
public class FlameHearthBlock extends BaseEntityBlock {
    public static final MapCodec<FlameHearthBlock> CODEC = simpleCodec(FlameHearthBlock::new);
    public static final EnumProperty<HearthCasing> CASING = EnumProperty.create("casing", HearthCasing.class);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty SUPPORTS = BooleanProperty.create("supports");
    private static final int LIGHT = 13;
    private static final VoxelShape BASIN = box(1, 0, 1, 15, 8, 15);
    private static final VoxelShape WITH_SUPPORTS = Shapes.or(BASIN, box(2, 8, 2, 14, 16, 14));

    public FlameHearthBlock(BlockBehaviour.Properties properties) {
        super(properties.lightLevel(state -> state.getValue(LIT) ? LIGHT : 0));
        registerDefaultState(stateDefinition.any().setValue(CASING, HearthCasing.PLAIN).setValue(LIT, false).setValue(SUPPORTS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CASING, LIT, SUPPORTS);
    }

    /** Whether what stands above needs the supports: a cauldron, unless it is a formed structure on its own legs. */
    static boolean needsSupports(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos.above()) instanceof AlchemyCauldronEntity cauldron
                && (cauldron.structure() == null || !cauldron.structure().isFormed());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(SUPPORTS, needsSupports(context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
            BlockPos pos, BlockPos neighbourPos) {
        return side == Direction.UP ? state.setValue(SUPPORTS, needsSupports(level, pos)) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SUPPORTS) ? WITH_SUPPORTS : BASIN;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlameHearthEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, CTDBlockEntities.FLAME_HEARTH.get(), (l, pos, s, hearth) -> hearth.tick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        Optional<HearthCasing> casing = HearthCasing.of(stack);
        if (casing.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            boolean bare = state.getValue(CASING) == casing.get();
            level.setBlockAndUpdate(pos, state.setValue(CASING, bare ? HearthCasing.PLAIN : casing.get()));
            level.playSound(null, pos, bare ? SoundEvents.COPPER_BREAK : SoundEvents.NETHERITE_BLOCK_PLACE,
                    SoundSource.BLOCKS, 0.8f, 1.2f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof FlameHearthEntity hearth) {
            hearth.use(serverPlayer);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
