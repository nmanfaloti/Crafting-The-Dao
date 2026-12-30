package net.ctd.ctdmod.village;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.ctd.ctdmod.remedy.RemedyBlockEntity;
import net.ctd.ctdmod.season.Season;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Knows which herbs of the field are the herbalist's, who never touches those of others, and what is left in the purse. */
public class HerbStallEntity extends RemedyBlockEntity {
    private static final String KEY = "insight.ctdmod.herb_stall.";
    private static final String PLOTS = "Plots";
    /** Set by the fields of villages: all that grows there is the herbalist's. */
    private static final String CLAIM = "Claim";
    private static final String DAY = "Day";
    private static final String SPENT = "Spent";
    private static final int CHECK = 40;
    /** How far the herbalist may be from the stall to buy. */
    private static final int EARSHOT = 24;
    private static final int HEADSHAKE = 40;

    private final Set<BlockPos> plots = new HashSet<>();
    private boolean claim;
    private long day;
    private int spent;

    /** Something to do in the field. */
    record Chore(Kind kind, BlockPos pos) {
        enum Kind {
            CUT, SOW, WATER
        }
    }

    public HerbStallEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.HERB_STALL.get(), pos, state);
    }

    long today() {
        return HerbAge.today(level);
    }

    static void tick(Level level, BlockPos pos, BlockState state, HerbStallEntity stall) {
        if ((level.getGameTime() + pos.asLong()) % CHECK != 0) {
            return;
        }
        Season season = HerbStallBlock.season(level);
        if (state.getValue(HerbStallBlock.SEASON) != season) {
            level.setBlockAndUpdate(pos, state.setValue(HerbStallBlock.SEASON, season));
        }
        if (stall.claim) {
            stall.claim = false;
            stall.field().stream().filter(plot -> level.getBlockState(plot).getBlock() instanceof HerbBlock).forEach(stall::sown);
            stall.setChanged();
        }
    }

    // THE FIELD

    /** Over each tilled block around. */
    private List<BlockPos> field() {
        int reach = StallSettings.REACH;
        List<BlockPos> field = new ArrayList<>();
        for (BlockPos plot : BlockPos.betweenClosed(worldPosition.offset(-reach, -StallSettings.STEP, -reach), worldPosition.offset(reach, StallSettings.STEP, reach))) {
            if (level.isLoaded(plot) && level.getBlockState(plot.below()).getBlock() instanceof FarmBlock) {
                field.add(plot.immutable());
            }
        }
        return field;
    }

    boolean isSown(BlockPos plot) {
        return plots.contains(plot);
    }

    void sown(BlockPos plot) {
        plots.add(plot.immutable());
        setChanged();
    }

    void cut(BlockPos plot) {
        plots.remove(plot);
        setChanged();
    }

    /** The most pressing one: what is ripe, then what is bare, then what is thirsty. */
    Optional<Chore> chore() {
        List<BlockPos> field = field();
        plots.removeIf(plot -> level.isLoaded(plot) && !(level.getBlockState(plot).getBlock() instanceof HerbBlock));
        List<Chore> ripe = new ArrayList<>();
        List<Chore> bare = new ArrayList<>();
        List<Chore> thirsty = new ArrayList<>();
        for (BlockPos plot : field) {
            BlockState state = level.getBlockState(plot);
            if (state.isAir()) {
                bare.add(new Chore(Chore.Kind.SOW, plot));
            } else if (isSown(plot)) {
                if (isRipe(state)) {
                    ripe.add(new Chore(Chore.Kind.CUT, plot));
                } else {
                    thirsty.add(new Chore(Chore.Kind.WATER, plot));
                }
            }
        }
        List<Chore> pressing = !ripe.isEmpty() ? ripe : !bare.isEmpty() ? bare : thirsty;
        return pressing.isEmpty() ? Optional.empty() : Optional.of(pressing.get(level.getRandom().nextInt(pressing.size())));
    }

    static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof HerbBlock && HerbBlock.years(state) >= HerbStage.YOUNG.years();
    }

    // THE PURSE

    private Optional<Villager> keeper() {
        GlobalPos here = GlobalPos.of(level.dimension(), worldPosition);
        return level.getEntitiesOfClass(Villager.class, new AABB(worldPosition).inflate(EARSHOT), villager -> HerbalistVillager.is(villager)
                && villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).filter(here::equals).isPresent()).stream().findFirst();
    }

    public int purse() {
        return today() == day ? StallSettings.PURSE - spent : StallSettings.PURSE;
    }

    /** @return why not, or null if it is done */
    @Nullable
    Component buy(ItemStack stack, Player player) {
        Deal deal = Deal.of(stack, HerbStallBlock.season(level), today()).orElseThrow();
        Optional<Villager> keeper = keeper();
        if (keeper.isEmpty()) {
            return Component.translatable("message.ctdmod.herb_stall.nobody");
        }
        if (stack.getCount() < deal.count()) {
            return Component.translatable("message.ctdmod.herb_stall.more", deal.count());
        }
        // The last deal of the day may empty the purse for more than is left in it
        if (purse() <= 0) {
            keeper.get().setUnhappyCounter(HEADSHAKE);
            keeper.get().playSound(SoundEvents.VILLAGER_NO);
            return Component.translatable("message.ctdmod.herb_stall.empty");
        }
        spent = StallSettings.PURSE - Math.max(0, purse() - deal.crystals());
        day = today();
        stack.shrink(deal.count());
        player.getInventory().placeItemBackInInventory(CTDItems.SPIRIT_CRYSTAL.stack(deal.crystals()));
        changed(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f);
        HerbEffects.show(level, Kind.FILLED, worldPosition.above(), 0);
        level.broadcastEntityEvent(keeper.get(), EntityEvent.VILLAGER_HAPPY);
        keeper.get().playSound(SoundEvents.VILLAGER_YES);
        return null;
    }

    @Override
    protected Iterable<ItemStack> contents() {
        return List.of();
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        Season season = getBlockState().getValue(HerbStallBlock.SEASON);
        tooltip.status(season.displayName());
        if (purse() > 0) {
            tooltip.detail(Component.translatable(KEY + "purse", purse()));
        } else {
            tooltip.problem(Component.translatable("message.ctdmod.herb_stall.empty"));
        }
        Deal.of(context.player().getMainHandItem(), season, today()).ifPresentOrElse(
                deal -> tooltip.nextStep(Component.translatable(KEY + "deal", deal.count(), deal.crystals())),
                () -> tooltip.nextStep(Component.translatable(KEY + "bring")));
    }

    // SAVED AND SENT

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLongArray(PLOTS, plots.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putBoolean(CLAIM, claim);
        tag.putLong(DAY, day);
        tag.putInt(SPENT, spent);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        plots.clear();
        for (long plot : tag.getLongArray(PLOTS)) {
            plots.add(BlockPos.of(plot));
        }
        claim = tag.getBoolean(CLAIM);
        day = tag.getLong(DAY);
        spent = tag.getInt(SPENT);
    }
}
