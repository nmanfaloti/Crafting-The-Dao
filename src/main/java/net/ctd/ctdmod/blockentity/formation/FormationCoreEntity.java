package net.ctd.ctdmod.blockentity.formation;

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import net.ctd.ctdmod.block.CTDMultiBlockControllerBlock;
import net.ctd.ctdmod.block.formation.FormationFlagBlock;
import net.ctd.ctdmod.blockentity.component.Transition;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationFuel;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationParticles;
import net.ctd.ctdmod.formation.FormationProgress;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.MentalLink;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Core of a formation: holds the plan and the fuel, and runs the formation while its four flags stand
 * and fuel is left. What the running formation does is up to its effect.
 * <p>
 * Everything happens on the server. Clients animate the {@code ACTIVE} block state, and get a copy of the saved
 * data for the insight tooltip.
 */
public class FormationCoreEntity extends BlockEntity implements ActiveFormation, InsightProvider {
    private static final String TAG_INVENTORY = "Inventory";
    private static final String TAG_OWNER = "Owner";
    private static final String TAG_OWNER_NAME = "OwnerName";
    private static final String TAG_OWNER_XP = "OwnerXp";
    private static final String TAG_RADIUS = "Radius";
    private static final String TAG_BURN_TIME = "BurnTime";

    /** Ticks between two checks of the flags, the plan and the owner's level. */
    private static final int CHECK_INTERVAL = 20;
    private static final int PARTICLE_INTERVAL = 10;
    private static final int TRANSITION_TICKS = 20;
    private static final int XP_PER_USE = 1;
    private static final int TICKS_PER_MINUTE = 20 * 60;

    private final FormationCoreInventory inventory = new FormationCoreInventory(this::sync);
    @Nullable
    private UUID owner;
    /** Kept to show it while the owner is offline. Empty if unknown. */
    private String ownerName = "";
    private FormationLevel ownerLevel = FormationLevel.NOVICE;
    /** The zone of the running formation, or {@code null} while it is off. */
    @Nullable
    private FormationShape shape;
    /** The running formation, or {@code null} while it is off. */
    @Nullable
    private Formation formation;
    /** Ticks left on the fuel item being used. Kept while the formation is off. */
    private int burnTime;
    private long lastUse = Long.MIN_VALUE;
    /** Client only: opening and closing of the ring. */
    private final Transition activation = new Transition(TRANSITION_TICKS);

    public FormationCoreEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.FORMATION_CORE.get(), pos, state);
    }

    // OWNER

    public void setOwner(Player player) {
        owner = player.getUUID();
        refreshOwner();
        sync();
    }

    /** Whether the player may control the core. */
    public boolean canBeUsedBy(Player player) {
        return owner == null || owner.equals(player.getUUID());
    }

    /** Whether the player owns the core. A core without an owner goes to the first player who uses it. */
    private boolean checkOwner(ServerPlayer player) {
        if (owner == null) {
            setOwner(player);
        }
        if (canBeUsedBy(player)) {
            return true;
        }
        tell(player, Component.translatable("message.ctdmod.formation.not_owner"));
        return false;
    }

    /** The owner if they are online, in any dimension. */
    @Nullable
    private ServerPlayer onlineOwner() {
        return owner == null ? null : ((ServerLevel) level).getServer().getPlayerList().getPlayer(owner);
    }

    /** Updates what the core knows of its owner, if they are online. */
    private void refreshOwner() {
        ServerPlayer player = onlineOwner();
        if (player == null) {
            return;
        }
        String name = player.getGameProfile().getName();
        FormationLevel mastery = FormationProgress.levelOf(player);
        if (mastery != ownerLevel || !name.equals(ownerName)) {
            ownerLevel = mastery;
            ownerName = name;
            sync();
        }
    }

    // PLAYER INTERACTION

    /** Puts the held plan or fuel in, and tells the player when it does not fit. */
    public void insert(ItemStack held, ServerPlayer player) {
        boolean isPlan = FormationPlanItem.isPlan(held);
        if (isPlan && !checkOwner(player)) {
            return;
        }
        ItemStack remainder = inventory.insertItem(
                isPlan ? FormationCoreInventory.PLAN : FormationCoreInventory.FUEL, held.copy(), false);
        int inserted = held.getCount() - remainder.getCount();
        if (inserted == 0) {
            tell(player, Component.translatable(refusalKey(isPlan, held)));
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            held.shrink(inserted);
        }
        playSound(SoundEvents.ITEM_FRAME_ADD_ITEM);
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
        if (!checkOwner(player)) {
            return;
        }
        ItemStack taken = inventory.takeAll(FormationCoreInventory.FUEL);
        if (taken.isEmpty()) {
            taken = inventory.takeAll(FormationCoreInventory.PLAN);
            if (!taken.isEmpty()) {
                deactivate();
            }
        }
        ItemHandlerHelper.giveItemToPlayer(player, taken);
    }

    /** Turns the formation on or off, and tells the player the result. */
    public void toggle(ServerPlayer player) {
        if (!checkOwner(player)) {
            return;
        }
        if (isActive()) {
            deactivate();
            tell(player, Component.translatable("message.ctdmod.formation.stopped"));
        } else {
            tell(player, activate());
        }
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    // RUNNING

    public boolean isActive() {
        return shape != null && formation != null;
    }

    /** The first thing that keeps the formation from starting, if any. Also works on the client. */
    public Optional<Component> problem() {
        if (inventory.plan().isEmpty()) {
            return Optional.of(Component.translatable("message.ctdmod.formation.no_plan"));
        }
        Formation planned = plannedFormation();
        if (planned == null) {
            return Optional.of(Component.translatable("message.ctdmod.formation.unknown_plan"));
        }
        int maxRadius = planned.maxRadius(ownerLevel);
        if (FormationShape.find(level, worldPosition, maxRadius).isEmpty()) {
            return Optional.of(Component.translatable("message.ctdmod.formation.no_flags", maxRadius));
        }
        if (burnTime <= 0 && !FormationFuel.isFuel(inventory.fuel())) {
            return Optional.of(Component.translatable("message.ctdmod.formation.no_fuel"));
        }
        return Optional.empty();
    }

    /** Starts the formation if nothing is missing. Returns what to tell the player. */
    private Component activate() {
        refreshOwner();
        Optional<Component> problem = problem();
        if (problem.isPresent()) {
            return problem.get();
        }
        formation = plannedFormation();
        shape = FormationShape.find(level, worldPosition, formation.maxRadius(ownerLevel)).orElseThrow();
        feed();
        FormationManager.add(level, this);
        showActive(true);
        lightFlags();
        playSound(SoundEvents.BEACON_ACTIVATE);
        return Component.translatable("message.ctdmod.formation.started", formationName(),
                shape.side(), shape.side(), minutesLeft());
    }

    /** Stops the formation. The fuel item being used keeps its remaining time. */
    private void deactivate() {
        if (shape == null) {
            return;
        }
        FormationManager.remove(level, this);
        putOutFlags();
        shape = null;
        formation = null;
        showActive(false);
        playSound(SoundEvents.BEACON_DEACTIVATE);
    }

    public void serverTick() {
        long time = level.getGameTime();
        if (time % CHECK_INTERVAL == 0) {
            refreshOwner();
        }
        if (shape == null) {
            return;
        }
        if (formation == null) {
            deactivate(); // Its datapack was removed since the last save
            return;
        }
        burnTime--;
        if (burnTime % TICKS_PER_MINUTE == 0) {
            sync(); // The tooltip shows the minutes left
        } else if (time % CHECK_INTERVAL == 0) {
            setChanged(); // Saves the remaining time
        }
        if (!feed() || time % CHECK_INTERVAL == 0 && !canGoOn()) {
            deactivate();
            return;
        }
        if (time % CHECK_INTERVAL == 0) {
            lightFlags(); // Another formation sharing a flag may have put it out
        }
        if (time % PARTICLE_INTERVAL == 0) {
            FormationParticles.spawn((ServerLevel) level, shape);
        }
    }

    private boolean canGoOn() {
        return shape.isIntact(level) && shape.radius() <= formation.maxRadius(ownerLevel);
    }

    /** Starts a new fuel item if the last one is used up. Returns whether the formation has fuel. */
    private boolean feed() {
        if (burnTime <= 0) {
            burnTime = inventory.consumeFuel();
        }
        return burnTime > 0;
    }

    /** How long the formation can run with the fuel inside, rounded up. */
    public int minutesLeft() {
        ItemStack fuel = inventory.fuel();
        return Mth.positiveCeilDiv(burnTime + fuel.getCount() * FormationFuel.durationOf(fuel), TICKS_PER_MINUTE);
    }

    @Nullable
    private ResourceKey<Formation> planKey() {
        return FormationPlanItem.formationOf(inventory.plan());
    }

    /** The formation named by the plan, or {@code null} if there is none or no datapack has it. */
    @Nullable
    private Formation plannedFormation() {
        ResourceKey<Formation> key = planKey();
        return key == null ? null : level.registryAccess().registryOrThrow(CTDRegistries.FORMATION).get(key);
    }

    private void showActive(boolean active) {
        level.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(CTDMultiBlockControllerBlock.ACTIVE, active));
    }

    private void lightFlags() {
        for (BlockPos corner : shape.corners()) {
            if (level.isLoaded(corner)) {
                FormationFlagBlock.setLit(level, corner, true);
            }
        }
    }

    /** Also reaches flags in unloaded chunks, which would otherwise stay lit for ever. */
    private void putOutFlags() {
        shape.corners().forEach(corner -> FormationFlagBlock.setLit(level, corner, false));
    }

    private void playSound(SoundEvent sound) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1f, 1f);
    }

    // INSIGHT TOOLTIP (client)

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        FormationCoreInsight.fill(this, tooltip, context);
    }

    /** Name of the formation of the plan. Only call it when there is one. */
    public Component formationName() {
        return Formation.displayName(planKey());
    }

    public ItemStack fuel() {
        return inventory.fuel();
    }

    /** Name of the owner, or an empty text if unknown. */
    public String ownerName() {
        return ownerName;
    }

    // ANIMATION (client)

    public void clientTick() {
        activation.tick(getBlockState().getValue(CTDMultiBlockControllerBlock.ACTIVE));
    }

    /** How far the ring is open, from 0 to 1. */
    public float activation(float partialTick) {
        return activation.get(partialTick);
    }

    // ACTIVE FORMATION

    @Override
    public Formation formation() {
        return formation;
    }

    @Override
    public FormationShape shape() {
        return shape;
    }

    @Override
    public FormationLevel ownerLevel() {
        return ownerLevel;
    }

    @Override
    public float efficiency() {
        return MentalLink.efficiency(level, worldPosition, owner, ownerLevel);
    }

    /** Gives XP to the owner, at most once per meditation gain however many players use the formation. */
    @Override
    public void onUsed() {
        long time = level.getGameTime();
        ServerPlayer player = onlineOwner();
        if (player == null || time < lastUse + CultivationSettings.MEDITATION_INTERVAL_TICKS) {
            return;
        }
        lastUse = time;
        FormationProgress.addXp(player, XP_PER_USE);
    }

    // LIFECYCLE

    /** Resumes a formation that was running when the chunk was saved. */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level.isClientSide() || shape == null) {
            return;
        }
        formation = plannedFormation();
        if (isActive()) {
            FormationManager.add(level, this);
        }
    }

    /** Also called when the chunk is unloaded: the formation is then paused. */
    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide()) {
            FormationManager.remove(level, this);
        }
        super.setRemoved();
    }

    /** Drops the plan and the fuel, and puts out the flags. */
    public void onBroken() {
        if (shape != null) {
            putOutFlags();
        }
        inventory.dropAll(level, worldPosition);
    }

    // SYNC

    /** Saves the core and sends it to the clients that see it. */
    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // NBT

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TAG_INVENTORY, inventory.serializeNBT(registries));
        if (owner != null) {
            tag.putUUID(TAG_OWNER, owner);
        }
        tag.putString(TAG_OWNER_NAME, ownerName);
        tag.putInt(TAG_OWNER_XP, ownerLevel.requiredXp());
        tag.putInt(TAG_BURN_TIME, burnTime);
        if (shape != null) {
            tag.putInt(TAG_RADIUS, shape.radius());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound(TAG_INVENTORY));
        owner = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
        ownerName = tag.getString(TAG_OWNER_NAME);
        ownerLevel = FormationLevel.fromXp(tag.getInt(TAG_OWNER_XP));
        burnTime = tag.getInt(TAG_BURN_TIME);
        shape = tag.contains(TAG_RADIUS) ? new FormationShape(worldPosition, tag.getInt(TAG_RADIUS)) : null;
    }
}
