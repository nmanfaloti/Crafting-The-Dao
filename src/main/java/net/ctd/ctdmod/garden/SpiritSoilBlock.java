package net.ctd.ctdmod.garden;

import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.VeinesSpirituelles;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Earth that holds Qi, which herbs drink as they grow. Spirit crystals fill it at once, a spirit vein nearby little by little. */
public class SpiritSoilBlock extends Block implements InsightProvider {
    public static final IntegerProperty QI = IntegerProperty.create("qi", 0, GardenSettings.FULL);
    private static final String KEY = "insight.ctdmod.spirit_soil.";
    /** One tick out of this many, a full soil lets some Qi go. */
    private static final int GLINTS = 24;

    public SpiritSoilBlock(Properties properties) {
        super(properties.randomTicks());
        registerDefaultState(stateDefinition.any().setValue(QI, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(QI);
    }

    public static int light(BlockState state) {
        return 2 * state.getValue(QI);
    }

    /** The Qi of this ground: none if it is not spirit soil. */
    static int qi(BlockGetter level, BlockPos ground) {
        BlockState state = level.getBlockState(ground);
        return state.getBlock() instanceof SpiritSoilBlock ? state.getValue(QI) : 0;
    }

    public static boolean isFull(Level level, BlockPos ground) {
        return qi(level, ground) == GardenSettings.FULL;
    }

    /** An herb took a point of its Qi. */
    static void drink(Level level, BlockPos ground) {
        int qi = qi(level, ground);
        if (qi > 0) {
            level.setBlockAndUpdate(ground, level.getBlockState(ground).setValue(QI, qi - 1));
        }
    }

    // FILLING

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!CTDItems.SPIRIT_CRYSTAL.is(stack) || state.getValue(QI) == GardenSettings.FULL) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            int grade = ItemGrade.clamp(GradedItemStack.getGradeFromStack(stack));
            server.setBlockAndUpdate(pos, state.setValue(QI, Math.min(GardenSettings.FULL, state.getValue(QI) + grade)));
            server.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.7f);
            HerbEffects.show(level, Kind.FILLED, pos.above(), 0);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(QI) < GardenSettings.FULL;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < GardenSettings.VEIN) {
            vein(level, pos).ifPresent(vein -> {
                level.setBlockAndUpdate(pos, state.setValue(QI, state.getValue(QI) + 1));
                HerbEffects.show(level, Kind.FLOW, pos.above(), Vec3.atCenterOf(vein), 0);
            });
        }
    }

    private static Optional<BlockPos> vein(Level level, BlockPos pos) {
        int range = CultivationSettings.SPIRIT_VEIN_RANGE;
        return BlockPos.findClosestMatch(pos, range, range, near -> level.isLoaded(near) && level.getBlockState(near).is(VeinesSpirituelles.VEINES));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(GLINTS) < state.getValue(QI)) {
            level.addParticle(CTDParticles.QI_GLINT.get(), pos.getX() + random.nextDouble(), pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(QI) * 5;
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        int qi = qi(context.level(), context.pos());
        tooltip.status(Component.translatable(KEY + "qi", qi, GardenSettings.FULL));
        if (qi < GardenSettings.FULL) {
            tooltip.nextStep(Component.translatable(KEY + (vein(context.level(), context.pos()).isPresent() ? "vein" : "crystal")));
        }
    }
}
