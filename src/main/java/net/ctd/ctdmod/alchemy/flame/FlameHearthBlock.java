package net.ctd.ctdmod.alchemy.flame;

import java.util.Optional;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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

/**
 * Stands under a cauldron and holds the flame of a player instead of a fire. Right-click with an empty hand sends
 * the flame or takes it back; right-click with the block of a {@link HearthCasing} covers it, without using the block
 * up, and doing it again bares it.
 */
public class FlameHearthBlock extends BaseEntityBlock {
    public static final MapCodec<FlameHearthBlock> CODEC = simpleCodec(FlameHearthBlock::new);
    public static final EnumProperty<HearthCasing> CASING = EnumProperty.create("casing", HearthCasing.class);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final int LIGHT = 13;

    public FlameHearthBlock(BlockBehaviour.Properties properties) {
        super(properties.lightLevel(state -> state.getValue(LIT) ? LIGHT : 0));
        registerDefaultState(stateDefinition.any().setValue(CASING, HearthCasing.PLAIN).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CASING, LIT);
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
