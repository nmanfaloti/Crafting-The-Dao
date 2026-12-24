package net.ctd.ctdmod.blockentity.formation;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.block.CTDMultiBlockControllerBlock;
import net.ctd.ctdmod.blockentity.component.Transition;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFuel;
import net.ctd.ctdmod.formation.FormationHost;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationParticles;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationSupport;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Core of a formation with flags: holds the plan and the fuel. The {@link FormationRunner} does the rest.
 * <p>
 * Everything happens on the server. Clients animate the {@code ACTIVE} block state, and get a copy of the saved
 * data for the insight tooltip.
 */
public class FormationCoreEntity extends BlockEntity implements FormationCenter, FormationHost, InsightProvider {
    private static final String TAG_INVENTORY = "Inventory";
    private static final String TAG_BURN_TIME = "BurnTime";
    private static final String TAG_BURN_GRADE = "BurnGrade";

    private static final int PARTICLE_INTERVAL = 10;
    private static final int TRANSITION_TICKS = 20;
    private static final int TICKS_PER_MINUTE = 20 * 60;

    private final FormationRunner runner = new FormationRunner(this, this, FormationSupport.FLAGS);
    private final FormationCoreInventory inventory = new FormationCoreInventory(runner::sync);
    /** Ticks left on the fuel item being used. Kept while the formation is off. */
    private int burnTime;
    /** Grade of that item. */
    private ItemGrade burnGrade = ItemGrade.min();
    /** Client only: opening and closing of the ring. */
    private final Transition activation = new Transition(TRANSITION_TICKS);
    private final FormationAnimation formationAnimation = new FormationAnimation();

    public FormationCoreEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.FORMATION_CORE.get(), pos, state);
    }

    @Override
    public FormationRunner runner() {
        return runner;
    }

    public void serverTick() {
        runner.serverTick();
        if (runner.isActive() && level.getGameTime() % PARTICLE_INTERVAL == 0) {
            FormationParticles.spawn((ServerLevel) level, runner.shape());
        }
    }

    // PLAYER INTERACTION

    /** Puts the held plan or fuel in, and tells the player when it does not fit. */
    public void insert(ItemStack held, ServerPlayer player) {
        boolean isPlan = FormationPlanItem.isPlan(held);
        if (isPlan && !runner.checkOwner(player)) {
            return;
        }
        ItemStack remainder = inventory.insertItem(
                isPlan ? FormationCoreInventory.PLAN : FormationCoreInventory.FUEL, held.copy(), false);
        int inserted = held.getCount() - remainder.getCount();
        if (inserted == 0) {
            FormationRunner.tell(player, Component.translatable(refusalKey(isPlan, held)));
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            held.shrink(inserted);
        }
        level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1f, 1f);
    }

    private String refusalKey(boolean isPlan, ItemStack held) {
        if (isPlan) {
            return "message.ctdmod.formation.plan_present";
        }
        return ItemStack.isSameItemSameComponents(inventory.fuel(), held)
                ? "message.ctdmod.formation.fuel_full" : "message.ctdmod.formation.fuel_mixed";
    }

    /** Gives the fuel back to the owner, or else the plan. */
    public void takeBack(ServerPlayer player) {
        if (!runner.checkOwner(player)) {
            return;
        }
        ItemStack taken = inventory.takeAll(FormationCoreInventory.FUEL);
        if (taken.isEmpty()) {
            taken = inventory.takeAll(FormationCoreInventory.PLAN);
            if (!taken.isEmpty()) {
                runner.deactivate();
            }
        }
        ItemHandlerHelper.giveItemToPlayer(player, taken);
    }

    // PLAN AND ENERGY

    @Nullable
    @Override
    public ResourceKey<Formation> planKey() {
        return FormationPlanItem.formationOf(inventory.plan());
    }

    @Override
    public Component noPlanMessage() {
        return Component.translatable(inventory.plan().isEmpty()
                ? "message.ctdmod.formation.no_plan" : "message.ctdmod.formation.unknown_plan");
    }

    @Override
    public Optional<Component> energyProblem() {
        return burnTime > 0 || FormationFuel.isFuel(inventory.fuel()) ? Optional.empty()
                : Optional.of(Component.translatable("message.ctdmod.formation.no_fuel"));
    }

    @Override
    public void startEnergy() {
        if (!isPermanent()) {
            feed();
        }
    }

    @Override
    public boolean useEnergy(int ticks) {
        if (isPermanent()) {
            return true;
        }
        int minutes = minutesOf(burnTime);
        burnTime -= ticks;
        if (!feed()) {
            return false;
        }
        if (minutesOf(burnTime) != minutes) {
            runner.sync(); // The tooltip shows the minutes left
        }
        return true;
    }

    /** Whether the fuel is a catalyst: the formation then lasts for ever and uses nothing. */
    @Override
    public boolean isPermanent() {
        return FormationFuel.isPermanent(inventory.fuel(), runner.ownerLevel());
    }

    /** Starts new fuel items if the last one is used up. Returns whether the formation has fuel. */
    private boolean feed() {
        while (burnTime <= 0 && FormationFuel.isFuel(inventory.fuel())) {
            burnGrade = FormationFuel.gradeOf(inventory.fuel());
            burnTime += inventory.consumeFuel();
        }
        burnTime = Math.max(burnTime, 0);
        return burnTime > 0;
    }

    @Override
    public Optional<ItemGrade> fuelGrade() {
        return Optional.of(isPermanent() ? FormationFuel.gradeOf(inventory.fuel()) : burnGrade);
    }

    /** How long the formation can run with the fuel inside, rounded up. */
    private int minutesLeft() {
        ItemStack fuel = inventory.fuel();
        int ticks = burnTime + fuel.getCount() * FormationFuel.durationOf(fuel);
        return minutesOf((int) (ticks / runner.runes().energyRate()));
    }

    private static int minutesOf(int ticks) {
        return Mth.positiveCeilDiv(ticks, TICKS_PER_MINUTE);
    }

    @Override
    public Component duration() {
        return isPermanent() ? Component.translatable("message.ctdmod.formation.duration.permanent")
                : Component.translatable("message.ctdmod.formation.duration.minutes", minutesLeft());
    }

    // INSIGHT TOOLTIP (client)

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        FormationInsight.fill(runner, this, tooltip, context);
    }

    @Override
    public void addEnergyInsight(InsightTooltip tooltip) {
        tooltip.detail(isPermanent() ? Component.translatable(FormationInsight.KEY + "permanent")
                : Component.translatable(FormationInsight.KEY + "time_left", minutesLeft()));
        ItemStack fuel = inventory.fuel();
        if (!fuel.isEmpty()) {
            tooltip.detail(Component.translatable(FormationInsight.KEY + "fuel", fuel.getCount(),
                    fuel.getHoverName(), FormationFuel.gradeOf(fuel).displayName()));
        }
    }

    // ANIMATION (client)

    public void clientTick() {
        activation.tick(getBlockState().getValue(CTDMultiBlockControllerBlock.ACTIVE));
        runner.clientTick();
        formationAnimation.tick(runner);
    }

    /** The great circle and the dome. */
    @Override
    public FormationAnimation formationAnimation() {
        return formationAnimation;
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        return formationAnimation.handleEvent(id) || super.triggerEvent(id, value);
    }

    /** How far the ring is open, from 0 to 1. */
    public float activation(float partialTick) {
        return activation.get(partialTick);
    }

    // LIFECYCLE

    @Override
    public void onLoad() {
        super.onLoad();
        runner.onLoad();
    }

    @Override
    public void setRemoved() {
        runner.onRemoved();
        super.setRemoved();
    }

    /** Drops the plan and the fuel, and puts out the flags. */
    public void onBroken() {
        runner.onBroken();
        inventory.dropAll(level, worldPosition);
    }

    // SYNC AND NBT

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        runner.save(tag);
        tag.put(TAG_INVENTORY, inventory.serializeNBT(registries));
        tag.putInt(TAG_BURN_TIME, burnTime);
        tag.putInt(TAG_BURN_GRADE, burnGrade.level());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        runner.load(tag);
        inventory.deserializeNBT(registries, tag.getCompound(TAG_INVENTORY));
        burnTime = tag.getInt(TAG_BURN_TIME);
        burnGrade = ItemGrade.fromLevel(tag.getInt(TAG_BURN_GRADE));
    }
}
