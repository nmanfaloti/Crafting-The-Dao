package net.ctd.ctdmod.combat.foe;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The foot of a {@link TrainingDummy}. Right-click without a weapon changes its blows, and while sneaking its rhythm. */
public final class TrainingDummyBlock extends BaseEntityBlock {
    /** In pixels. */
    static final int HEIGHT = 2;
    private static final MapCodec<TrainingDummyBlock> CODEC = simpleCodec(TrainingDummyBlock::new);
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, HEIGHT, 15);

    public TrainingDummyBlock(Properties properties) {
        super(properties);
    }

    static boolean isArmed(Player player) {
        return CombatStyles.of(player.getMainHandItem()).isPresent();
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrainingDummyBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CTDBlockEntities.TRAINING_DUMMY.get(), (l, pos, s, base) -> base.tick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (isArmed(player) || !(level.getBlockEntity(pos) instanceof TrainingDummyBlockEntity base)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            base.change(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState to, boolean moved) {
        if (!state.is(to.getBlock()) && level.getBlockEntity(pos) instanceof TrainingDummyBlockEntity base) {
            base.takeAway();
        }
        super.onRemove(state, level, pos, to, moved);
    }
}
