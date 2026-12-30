package net.ctd.ctdmod.herb;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.garden.Crossing;
import net.ctd.ctdmod.garden.Garden;
import net.ctd.ctdmod.garden.Neighbours;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.ctd.ctdmod.season.Seasons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A spirit herb in the ground. Each step of its {@code age} is a century, up to 1000 years. Bone meal does nothing to it: only
 * time does, and formations. Its soils are the block tag {@code herb_soil/<name>}.
 */
public class HerbBlock extends BushBlock implements InsightProvider {
    private static final int CENTURIES = HerbAge.OLDEST / HerbAge.CENTURY;
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, CENTURIES);
    private static final String KEY = "insight.ctdmod.herb.";
    /** One tick out of this many, an ancestral herb lets a golden mote go. */
    private static final int MOTES = 2;

    private final HerbNeed need;
    private final ForgeElement element;
    private final Supplier<HerbItem> herb;
    private final boolean common;

    /**
     * @param element see {@link net.ctd.ctdmod.garden.Neighbours}
     * @param herb   what it gives, from its first century on
     * @param common whether it may give a second seed: a rare herb never does
     */
    public HerbBlock(Properties properties, HerbNeed need, ForgeElement element, Supplier<HerbItem> herb, boolean common) {
        super(properties);
        this.need = need;
        this.element = element;
        this.herb = herb;
        this.common = common;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends HerbBlock> codec() {
        return simpleCodec(properties -> new HerbBlock(properties, need, element, herb, common));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    public HerbNeed need() {
        return need;
    }

    /** By which its neighbours help it or harm it. */
    public ForgeElement element() {
        return element;
    }

    /** Whether it gives a constitution. */
    public boolean isRare() {
        return !common;
    }

    public static int years(BlockState state) {
        return state.getValue(AGE) * HerbAge.CENTURY;
    }

    public BlockState aged(int years) {
        return defaultBlockState().setValue(AGE, Math.clamp(years / HerbAge.CENTURY, 0, CENTURIES));
    }

    public static int light(BlockState state) {
        return state.getValue(AGE) == CENTURIES ? HerbSettings.ANCESTRAL_LIGHT : 0;
    }

    // GROWING

    public TagKey<Block> soils() {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(this);
        return TagKey.create(Registries.BLOCK, id.withPrefix("herb_soil/"));
    }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return ground.is(soils());
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < CENTURIES;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isAreaLoaded(pos, 1) || !need.isMet(level, pos)) {
            return;
        }
        boolean grows = random.nextFloat() < HerbSettings.chance(years(state)) * need.speed(level, pos) * Garden.speed(level, pos, element) * Seasons.speed(level, pos, element);
        if (CommonHooks.canCropGrow(level, pos, state, grows)) {
            level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
            Garden.grown(level, pos, random);
            HerbEffects.grown(level, pos, years(state), years(state) + HerbAge.CENTURY, element.color());
        }
    }

    // CUTTING

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && years(state) >= HerbStage.YOUNG.years()) {
            Kind kind = player.getMainHandItem().is(JadeShearsItem.CUTTERS) ? Kind.CUT : Kind.SOILED;
            HerbEffects.show(level, kind, pos, player.position(), element.color());
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Its age is that of the plant. Only {@link JadeShearsItem#CUTTERS} keep it pure. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder loot) {
        List<ItemStack> drops = new ArrayList<>();
        ItemStack seeds = new ItemStack(this);
        int years = years(state);
        if (years >= HerbStage.YOUNG.years()) {
            ItemStack picked = new ItemStack(herb.get());
            ItemStack tool = loot.getOptionalParameter(LootContextParams.TOOL);
            HerbAge.set(picked, HerbAge.picked(years, tool != null && tool.is(JadeShearsItem.CUTTERS), HerbAge.today(loot.getLevel())));
            drops.add(picked);
            if (common && loot.getLevel().getRandom().nextFloat() < HerbSettings.SECOND_SEED) {
                seeds.grow(1);
            }
        }
        drops.add(seeds);
        return drops;
    }

    // LOOKS

    private static final VoxelShape[] SHAPES = {
        Block.box(5, 0, 5, 11, 5, 11), Block.box(4, 0, 4, 12, 9, 12), Block.box(3, 0, 3, 13, 13, 13), Block.box(2, 0, 2, 14, 15, 14)};

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[HerbStage.of(years(state)).ordinal()];
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(AGE) == CENTURIES && random.nextInt(MOTES) == 0) {
            Vec3 at = pos.getBottomCenter();
            level.addParticle(CTDParticles.HERB_MOTE.get(), at.x + (random.nextDouble() - 0.5) * 0.9,
                    at.y + 0.1 + random.nextDouble() * 0.7, at.z + (random.nextDouble() - 0.5) * 0.9, 0, 0.012, 0);
        }
    }

    // LORGNETTE

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        BlockState state = context.level().getBlockState(context.pos());
        int years = years(state);
        tooltip.status(HerbStage.of(years).displayName());
        if (years < HerbAge.OLDEST && !need.isMet(context.level(), context.pos())) {
            tooltip.problem(need.description());
        }
        Neighbours neighbours = Neighbours.of(context.level(), context.pos(), element);
        if (neighbours.helping() > 0) {
            tooltip.detail(Component.translatable(KEY + "helped", neighbours.helping()));
        }
        if (neighbours.harming() > 0) {
            tooltip.problem(Component.translatable(KEY + "harmed", neighbours.harming()));
        }
        float season = Seasons.speed(context.level(), context.pos(), element);
        if (years < HerbAge.OLDEST && season > 1) {
            tooltip.detail(Component.translatable(KEY + "season"));
        } else if (years < HerbAge.OLDEST && season < 1) {
            tooltip.problem(Component.translatable(KEY + "winter"));
        }
        if (Crossing.mate(context.level(), context.pos(), state).isPresent()) {
            tooltip.detail(Component.translatable(KEY + "mate"));
        }
        if (years >= HerbStage.YOUNG.years()) {
            tooltip.nextStep(Component.translatable(KEY + "cut"));
        }
    }
}
