package net.ctd.ctdmod.multiblock;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;

/**
 * Invisible block put in the empty places that the model of a formed structure goes through, to give the model its
 * collision there. It has no item: {@link MultiblockState} places it when the structure forms and removes it when it
 * is undone. For players it is the controller: same clicks, same hardness, and breaking it breaks the controller.
 */
public class MultiblockFillerBlock extends MultiblockPartBlock {
    public static final MapCodec<MultiblockFillerBlock> CODEC = simpleCodec(MultiblockFillerBlock::new);

    public MultiblockFillerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockPos controller = formedController(state, level, pos);
        return controller == null ? super.getDestroyProgress(state, player, level, pos)
                : level.getBlockState(controller).getDestroyProgress(player, level, controller);
    }

    /** The controller is broken instead; undoing the structure then removes this block. */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest,
            FluidState fluid) {
        BlockPos controller = formedController(state, level, pos);
        if (controller == null) {
            return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.gameMode.destroyBlock(controller);
        }
        return false;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        BlockPos controller = formedController(state, level, pos);
        return controller == null ? ItemStack.EMPTY
                : level.getBlockState(controller).getCloneItemStack(target, level, controller, player);
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        BlockPos controller = formedController(state, level, pos);
        return controller == null ? super.getSoundType(state, level, pos, entity)
                : level.getBlockState(controller).getSoundType(level, controller, entity);
    }

    /** Cleans up a filler left behind without its structure (world edited by a command or another mod). */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos controller = formedController(state, level, pos);
        if (controller == null || !(level.getBlockEntity(controller) instanceof MultiblockController owner)
                || owner.structure() == null || !owner.structure().isFormed()) {
            level.removeBlock(pos, false);
        }
    }
}
