package net.ctd.ctdmod.orchard;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDOrchard;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.garden.SpiritSoilBlock;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What hangs under the leaves of the peach tree: a flower, a green peach, a ripe one. A ripe peach whose tree stands on a full
 * spirit soil may drink all its Qi: it then becomes a peach of immortality.
 */
public class PeachFruitBlock extends Block implements InsightProvider {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    public static final int RIPE = 2;
    public static final int IMMORTAL = 3;
    private static final int GOLD = 0xFFC94A;
    private static final String KEY = "insight.ctdmod.peach.";
    private static final VoxelShape FLOWER = box(5, 11, 5, 11, 16, 11);
    private static final VoxelShape FRUIT = box(4, 5, 4, 12, 16, 12);

    public PeachFruitBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(PeachFruitBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    public static int light(BlockState state) {
        return state.getValue(AGE) == IMMORTAL ? OrchardSettings.IMMORTAL_LIGHT : 0;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AGE) == 0 ? FLOWER : FRUIT;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.above()).getBlock() instanceof PeachLeavesBlock;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState near, LevelAccessor level, BlockPos pos, BlockPos nearPos) {
        return side == Direction.UP && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, near, level, pos, nearPos);
    }

    // GROWING

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < IMMORTAL;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (age < RIPE) {
            if (random.nextFloat() < OrchardSettings.RIPENS) {
                level.setBlockAndUpdate(pos, state.setValue(AGE, age + 1));
            }
        } else if (random.nextFloat() < OrchardSettings.IMMORTAL) {
            fullSoil(level, pos).ifPresent(soil -> {
                level.setBlockAndUpdate(soil, level.getBlockState(soil).setValue(SpiritSoilBlock.QI, 0));
                level.setBlockAndUpdate(pos, state.setValue(AGE, IMMORTAL));
                HerbEffects.show(level, Kind.FLOW, pos, Vec3.atCenterOf(soil).add(0, 0.6, 0), GOLD);
                HerbEffects.show(level, Kind.GROWN, pos, GOLD);
            });
        }
    }

    /** That of its tree, if it is there and holds all the Qi it can. */
    private static Optional<BlockPos> fullSoil(Level level, BlockPos fruit) {
        BlockPos middle = fruit.below(OrchardSettings.ROOTS_DEEP / 2);
        int wide = OrchardSettings.ROOTS_WIDE;
        if (!level.hasChunksAt(middle.offset(-wide, 0, -wide), middle.offset(wide, 0, wide))) {
            return Optional.empty();
        }
        return BlockPos.findClosestMatch(middle, wide, OrchardSettings.ROOTS_DEEP / 2, near ->
                level.getBlockState(near).is(CTDBlocks.SPIRIT_SOIL.block()) && SpiritSoilBlock.isFull(level, near)
                        && level.getBlockState(near.above()).is(Blocks.CHERRY_LOG)).map(BlockPos::immutable);
    }

    // PICKING

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(AGE) < RIPE) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.removeBlock(pos, false);
            popResource(level, pos, picked(state));
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.8f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static ItemStack picked(BlockState state) {
        return (state.getValue(AGE) == IMMORTAL ? CTDOrchard.IMMORTAL_PEACH : CTDOrchard.SPIRIT_PEACH).stack();
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder loot) {
        return state.getValue(AGE) < RIPE ? List.of() : List.of(picked(state));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return picked(state);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(AGE) == IMMORTAL && random.nextInt(3) == 0) {
            level.addParticle(CTDParticles.HERB_MOTE.get(), pos.getX() + 0.2 + 0.6 * random.nextDouble(), pos.getY() + 0.2 + 0.5 * random.nextDouble(),
                    pos.getZ() + 0.2 + 0.6 * random.nextDouble(), 0, -0.01, 0);
        }
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        int age = context.level().getBlockState(context.pos()).getValue(AGE);
        tooltip.status(Component.translatable(KEY + age));
        if (age == RIPE) {
            tooltip.detail(Component.translatable(KEY + (fullSoil(context.level(), context.pos()).isPresent() ? "drinks" : "thirsty")));
        }
        if (age >= RIPE) {
            tooltip.nextStep(Component.translatable(KEY + "pick"));
        }
    }
}
