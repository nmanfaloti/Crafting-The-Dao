package net.ctd.ctdmod.blockentity.formation;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.block.CTDMultiBlockControllerBlock;
import net.ctd.ctdmod.blockentity.component.Transition;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationHost;
import net.ctd.ctdmod.formation.FormationKnowledge;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationParticles;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationSupport;
import net.ctd.ctdmod.formation.HiddenParts;
import net.ctd.ctdmod.formation.journal.FormationJournal;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Core of a formation with flags: holds the plan and the fuel. The {@link FormationRunner} does the rest.
 * <p>
 * Everything happens on the server. Clients animate the {@code ACTIVE} block state, and get a copy of the saved
 * data for the insight tooltip.
 */
public class FormationCoreEntity extends BlockEntity implements FormationCenter, FormationHost, InsightProvider {
    private static final String TAG_INVENTORY = "Inventory";

    private static final int PARTICLE_INTERVAL = 10;
    private static final int TRANSITION_TICKS = 20;

    /** Tells its model to draw nothing, see {@link HiddenParts}. */
    public static final ModelProperty<Boolean> HIDDEN = new ModelProperty<>();

    private final FormationRunner runner = new FormationRunner(this, this, FormationSupport.FLAGS);
    private final FormationCoreInventory inventory = new FormationCoreInventory(runner::sync);
    private final FormationEnergy energy = new FormationEnergy(runner, inventory, FormationCoreInventory.FUEL);
    /** Client only: opening and closing of the ring. */
    private final Transition activation = new Transition(TRANSITION_TICKS);
    private final FormationAnimation formationAnimation = new FormationAnimation();
    /** Client only: whether the player does not see it. */
    private boolean hidden;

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
            FormationParticles.spawn((ServerLevel) level, runner);
        }
    }

    // PLAYER INTERACTION

    /** Puts the held plan or fuel in, and tells the player when it does not fit. */
    public void insert(ItemStack held, ServerPlayer player) {
        Optional<String> refusal;
        if (!FormationPlanItem.isPlan(held)) {
            refusal = energy.insert(held, player);
        } else if (runner.checkOwner(player)) {
            refusal = insertPlan(held, player);
        } else {
            return;
        }
        if (refusal.isPresent()) {
            FormationRunner.tell(player, Component.translatable(refusal.get()));
        } else {
            level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1f, 1f);
        }
    }

    private Optional<String> insertPlan(ItemStack held, ServerPlayer player) {
        ResourceKey<Formation> formation = FormationPlanItem.formationOf(held);
        if (formation != null && !FormationKnowledge.canUse(player, formation)) {
            return Optional.of(FormationKnowledge.UNKNOWN);
        }
        int inserted = held.getCount()
                - inventory.insertItem(FormationCoreInventory.PLAN, held.copy(), false).getCount();
        if (inserted == 0) {
            return Optional.of("message.ctdmod.formation.plan_present");
        }
        if (!player.hasInfiniteMaterials()) {
            held.shrink(inserted);
        }
        return Optional.empty();
    }

    /** Gives the fuel back to the owner, or else the plan. Returns whether there was something to do. */
    public boolean takeBack(ServerPlayer player) {
        if (!runner.checkOwner(player) || energy.takeBack(player)) {
            return true;
        }
        if (!hasPlan()) {
            return false;
        }
        if (runner.canTakePlan()) {
            takePlan(player);
        } else {
            FormationRunner.tell(player, Component.translatable("message.ctdmod.formation.breached"));
        }
        return true;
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
    public boolean keepsPlan() {
        return true;
    }

    @Override
    public boolean hasPlan() {
        return !inventory.plan().isEmpty();
    }

    @Override
    public void takePlan(ServerPlayer player) {
        ItemStack plan = inventory.takeAll(FormationCoreInventory.PLAN);
        runner.deactivate();
        ItemHandlerHelper.giveItemToPlayer(player, plan);
    }

    @Override
    public Optional<Component> energyProblem() {
        return energy.problem();
    }

    @Override
    public void startEnergy() {
        energy.feed();
    }

    @Override
    public boolean useEnergy(int ticks) {
        return energy.use(ticks);
    }

    @Override
    public boolean addQi(int ticks) {
        return energy.addQi(ticks);
    }

    @Override
    public boolean hasCrystals() {
        return energy.hasCrystals();
    }

    @Override
    public void takeCrystals(ServerPlayer player) {
        energy.takeBack(player);
    }

    @Override
    public int ticksLeft() {
        return energy.ticksLeft();
    }

    @Override
    public Optional<ItemGrade> fuelGrade() {
        return Optional.of(energy.grade());
    }

    @Override
    public Component duration() {
        return energy.duration();
    }

    // INSIGHT TOOLTIP (client)

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        FormationInsight.fill(runner, this, tooltip, context);
    }

    @Override
    public void addEnergyInsight(InsightTooltip tooltip) {
        energy.addInsight(tooltip);
    }

    // ANIMATION (client)

    public void clientTick() {
        activation.tick(getBlockState().getValue(CTDMultiBlockControllerBlock.ACTIVE));
        runner.clientTick();
        formationAnimation.tick(runner);
        followHiding();
    }

    /** Its model is a part of the world, which is only drawn again when asked. */
    private void followHiding() {
        boolean nowHidden = HiddenParts.isHiddenHere(level, worldPosition);
        if (nowHidden != hidden) {
            hidden = nowHidden;
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    public ModelData getModelData() {
        return hidden ? ModelData.of(HIDDEN, true) : ModelData.EMPTY;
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
        return FormationJournal.hideIn(saveCustomOnly(registries));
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
        energy.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        runner.load(tag);
        inventory.deserializeNBT(registries, tag.getCompound(TAG_INVENTORY));
        energy.load(tag);
    }
}
