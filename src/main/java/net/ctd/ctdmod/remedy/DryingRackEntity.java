package net.ctd.ctdmod.remedy;

import java.util.Arrays;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDRemedies;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Herbs that hang to dry. The date tells which are dry, so nothing ticks. */
public class DryingRackEntity extends RemedyBlockEntity {
    public static final int HOOKS = 4;
    private static final String KEY = "insight.ctdmod.drying_rack.";
    private static final String SINCE_TAG = "Since";

    /** Fresh, as they were hung. */
    private final NonNullList<ItemStack> herbs = NonNullList.withSize(HOOKS, ItemStack.EMPTY);
    private long[] since = new long[HOOKS];

    public DryingRackEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.DRYING_RACK.get(), pos, state);
    }

    public boolean isDry(int hook) {
        return !herbs.get(hook).isEmpty() && level.getGameTime() - since[hook] >= RemedySettings.DRYING;
    }

    /** What hangs there now: the herb, then what it has dried into. */
    public ItemStack on(int hook) {
        ItemStack herb = herbs.get(hook);
        return isDry(hook) ? Remedy.of(herb).map(remedy -> CTDRemedies.DRIED_HERB.get().of(remedy, 1)).orElse(herb) : herb;
    }

    private int freeHook() {
        for (int hook = 0; hook < HOOKS; hook++) {
            if (herbs.get(hook).isEmpty()) {
                return hook;
            }
        }
        return -1;
    }

    boolean accepts(ItemStack stack) {
        return freeHook() >= 0 && RemedyKind.of(stack).isPresent();
    }

    /** Hangs one herb of the stack. */
    public void hang(ItemStack stack, Player player) {
        int hook = freeHook();
        herbs.set(hook, HerbAge.settle(stack.consumeAndReturn(1, player), HerbAge.today(level)));
        since[hook] = level.getGameTime();
        changed(SoundEvents.CAVE_VINES_PLACE, 1.1f);
    }

    /** Gives back all the dry herbs, or the last one hung if none is. */
    public void take(Player player) {
        boolean found = false;
        for (int hook = 0; hook < HOOKS; hook++) {
            if (isDry(hook)) {
                give(hook, player);
                found = true;
            }
        }
        for (int hook = HOOKS - 1; hook >= 0 && !found; hook--) {
            if (!herbs.get(hook).isEmpty()) {
                give(hook, player);
                found = true;
            }
        }
        if (found) {
            changed(SoundEvents.CAVE_VINES_PICK_BERRIES, 0.9f);
        }
    }

    private void give(int hook, Player player) {
        ItemStack stack = on(hook);
        herbs.set(hook, ItemStack.EMPTY);
        ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    @Override
    protected Iterable<ItemStack> contents() {
        return java.util.stream.IntStream.range(0, HOOKS).mapToObj(this::on).toList();
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        long hung = herbs.stream().filter(herb -> !herb.isEmpty()).count();
        long dry = java.util.stream.IntStream.range(0, HOOKS).filter(this::isDry).count();
        if (hung == 0) {
            tooltip.nextStep(Component.translatable(KEY + "empty"));
        } else if (dry > 0) {
            tooltip.nextStep(Component.translatable(KEY + "dry", dry));
        }
        if (hung > dry) {
            tooltip.status(Component.translatable(KEY + "drying", hung - dry));
        }
    }

    // SAVED AND SENT

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, herbs, registries);
        tag.putLongArray(SINCE_TAG, since);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        herbs.clear();
        ContainerHelper.loadAllItems(tag, herbs, registries);
        since = Arrays.copyOf(tag.getLongArray(SINCE_TAG), HOOKS);
    }
}
