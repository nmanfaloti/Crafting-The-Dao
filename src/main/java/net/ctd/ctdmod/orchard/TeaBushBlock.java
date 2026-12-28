package net.ctd.ctdmod.orchard;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.core.definition.CTDOrchard;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.garden.Garden;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A tea bush, picked again and again. Its buds are at their best at dawn. */
public class TeaBushBlock extends BushBlock implements InsightProvider {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    public static final int BUDS = 3;
    private static final int PICKED = 1;
    private static final int DAY = 24000;
    private static final String KEY = "insight.ctdmod.tea.";
    private static final VoxelShape[] SHAPES = {box(5, 0, 5, 11, 6, 11), box(3, 0, 3, 13, 10, 13), box(1, 0, 1, 15, 14, 15), box(1, 0, 1, 15, 15, 15)};

    public TeaBushBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return simpleCodec(TeaBushBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(AGE)];
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < BUDS;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isAreaLoaded(pos, 1) && level.getRawBrightness(pos, 0) >= 9
                && random.nextFloat() < OrchardSettings.TEA * Garden.speed(level, pos, ForgeElement.WOOD)) {
            level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
        }
    }

    public static boolean isDawn(Level level) {
        long time = level.getDayTime() % DAY;
        return time >= OrchardSettings.DAWN || time < OrchardSettings.MORNING;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(AGE) < BUDS) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            int leaves = 2 + level.random.nextInt(2);
            popResource(level, pos, CTDOrchard.TEA_LEAVES.stack(isDawn(level) ? 2 * leaves : leaves));
            level.setBlockAndUpdate(pos, state.setValue(AGE, PICKED));
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 1.2f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return CTDOrchard.TEA_SEEDS.stack();
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        boolean buds = context.level().getBlockState(context.pos()).getValue(AGE) == BUDS;
        tooltip.status(Component.translatable(KEY + (buds ? "buds" : "grows")));
        if (buds) {
            tooltip.nextStep(Component.translatable(KEY + (isDawn(context.level()) ? "dawn" : "pick")));
        }
    }
}
