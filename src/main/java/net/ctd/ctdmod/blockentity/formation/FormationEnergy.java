package net.ctd.ctdmod.blockentity.formation;

import java.util.Optional;

import net.ctd.ctdmod.formation.FormationFuel;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.QiGift;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What feeds a formation: the Qi given by players, then a stack of crystals. Counted in ticks of normal use for a
 * novice, and kept while the formation is off.
 */
final class FormationEnergy {
    private static final String TAG_BURN_TIME = "BurnTime";
    private static final String TAG_BURN_GRADE = "BurnGrade";
    private static final String TAG_QI_TIME = "QiTime";
    private static final int TICKS_PER_MINUTE = 20 * 60;
    /** The clients are told what is left each time it goes down by this many ticks. */
    private static final int SYNC_STEP = TICKS_PER_MINUTE / 4;

    private final FormationRunner runner;
    private final ItemStackHandler items;
    private final int slot;
    /** Ticks left on the crystal being used. */
    private int burnTime;
    /** Grade of that crystal. */
    private ItemGrade burnGrade = ItemGrade.min();
    /** Ticks left of the Qi given by players, used first. */
    private int qiTime;
    // The crystals counted last, how many there were, and the ticks they give in all
    private ItemStack counted = ItemStack.EMPTY;
    private int countedSize;
    private int countedTicks;

    /** @param slot where the crystals are in the items of the centre */
    FormationEnergy(FormationRunner runner, ItemStackHandler items, int slot) {
        this.runner = runner;
        this.items = items;
        this.slot = slot;
    }

    private ItemStack crystals() {
        return items.getStackInSlot(slot);
    }

    boolean hasCrystals() {
        return !crystals().isEmpty();
    }

    // PLAYERS

    /** Puts crystals in. Returns why none fits, as a translation key, or empty if some did. */
    Optional<String> insert(ItemStack held, ServerPlayer player) {
        if (!runner.needsFuel()) {
            return Optional.of("message.ctdmod.formation.fuel_useless");
        }
        int inserted = held.getCount() - items.insertItem(slot, held.copy(), false).getCount();
        if (inserted == 0) {
            return Optional.of(ItemStack.isSameItemSameComponents(crystals(), held)
                    ? "message.ctdmod.formation.fuel_full" : "message.ctdmod.formation.fuel_mixed");
        }
        if (!player.hasInfiniteMaterials()) {
            held.shrink(inserted);
        }
        return Optional.empty();
    }

    /** Gives the crystals back. Returns whether there were some. */
    boolean takeBack(ServerPlayer player) {
        ItemStack taken = items.extractItem(slot, crystals().getCount(), false);
        boolean found = !taken.isEmpty();
        ItemHandlerHelper.giveItemToPlayer(player, taken);
        return found;
    }

    /** Adds the Qi of a player. Returns whether there was room for all of it. */
    boolean addQi(int ticks) {
        if (qiTime + ticks > QiGift.MAX_TICKS) {
            return false;
        }
        qiTime += ticks;
        runner.sync();
        return true;
    }

    // USE

    Optional<Component> problem() {
        return burnTime > 0 || qiTime > 0 || FormationFuel.isFuel(crystals()) ? Optional.empty()
                : Optional.of(Component.translatable("message.ctdmod.formation.no_fuel", QiGift.keyName()));
    }

    /** Takes the energy of this many ticks. Returns whether there is some left. */
    boolean use(int ticks) {
        if (ticks == 0) {
            return feed();
        }
        int step = ticksLeft() / SYNC_STEP;
        int fromQi = Math.min(qiTime, ticks);
        qiTime -= fromQi;
        burnTime -= ticks - fromQi;
        boolean fed = feed();
        if (fed && ticksLeft() / SYNC_STEP != step) {
            runner.sync();
        }
        return fed;
    }

    /** Starts new crystals if the last one is used up. Returns whether there is some energy. */
    boolean feed() {
        while (burnTime <= 0 && qiTime <= 0 && FormationFuel.isFuel(crystals())) {
            burnGrade = FormationFuel.gradeOf(crystals());
            burnTime += FormationFuel.durationOf(items.extractItem(slot, 1, false));
        }
        burnTime = Math.max(burnTime, 0);
        return burnTime > 0 || qiTime > 0;
    }

    /** Grade of the crystals. Qi alone counts as the lowest one. */
    ItemGrade grade() {
        if (burnTime > 0) {
            return burnGrade;
        }
        return crystals().isEmpty() ? ItemGrade.min() : FormationFuel.gradeOf(crystals());
    }

    /** Gives some energy to a formation that was running before it needed any. */
    void giveTo(int ticks) {
        burnTime = Math.max(burnTime, ticks);
    }

    int ticksLeft() {
        return qiTime + burnTime + crystalTicks();
    }

    /** Asked several times per tick, while the crystals seldom change. */
    private int crystalTicks() {
        ItemStack stack = crystals();
        if (stack != counted || stack.getCount() != countedSize) {
            counted = stack;
            countedSize = stack.getCount();
            countedTicks = countedSize * FormationFuel.durationOf(stack);
        }
        return countedTicks;
    }

    /** How long the formation can run with what is inside, rounded up. */
    private int minutesLeft() {
        return Mth.positiveCeilDiv((int) (ticksLeft() / runner.energyRate()), TICKS_PER_MINUTE);
    }

    // TEXTS

    Component duration() {
        return Component.translatable("message.ctdmod.formation.duration.minutes", minutesLeft());
    }

    void addInsight(InsightTooltip tooltip) {
        tooltip.detail(Component.translatable(FormationInsight.KEY + "time_left", minutesLeft()));
        ItemStack fuel = crystals();
        if (!fuel.isEmpty()) {
            tooltip.detail(Component.translatable(FormationInsight.KEY + "fuel", fuel.getCount(),
                    fuel.getHoverName(), FormationFuel.gradeOf(fuel).displayName()));
        }
        if (qiTime > 0) {
            tooltip.detail(Component.translatable(FormationInsight.KEY + "given_qi",
                    Mth.positiveCeilDiv((int) (qiTime / runner.energyRate()), TICKS_PER_MINUTE)));
        }
    }

    // NBT

    void save(CompoundTag tag) {
        tag.putInt(TAG_BURN_TIME, burnTime);
        tag.putInt(TAG_BURN_GRADE, burnGrade.level());
        tag.putInt(TAG_QI_TIME, qiTime);
    }

    void load(CompoundTag tag) {
        burnTime = tag.getInt(TAG_BURN_TIME);
        burnGrade = ItemGrade.fromLevel(tag.getInt(TAG_BURN_GRADE));
        qiTime = tag.getInt(TAG_QI_TIME);
    }

    /** Whether a formation was saved with its energy, which the runes did not need before. */
    static boolean isIn(CompoundTag tag) {
        return tag.contains(TAG_BURN_TIME);
    }
}
