package net.ctd.ctdmod.formation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.ActiveRunes;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Runs the formation of a block entity standing at its centre: knows its owner, starts it, checks its corners and
 * stops it. Shared by every {@link FormationSupport}; the {@link FormationHost} brings the plan and the energy.
 * <p>
 * The block of the centre must have the {@code LIT} state, which shows whether the formation runs.
 */
public final class FormationRunner implements ActiveFormation {
    private static final String TAG_OWNER = "Owner";
    private static final String TAG_OWNER_NAME = "OwnerName";
    private static final String TAG_OWNER_XP = "OwnerXp";
    private static final String TAG_RADIUS = "Radius";
    private static final String TAG_EFFECT_DATA = "EffectData";

    // Block events of the centre, telling the clients what to show
    public static final int EVENT_HIT = 2;
    public static final int EVENT_SHATTER = 3;

    /** Ticks between two checks of the corners and the owner's level. */
    private static final int CHECK_INTERVAL = 20;
    private static final int XP_PER_USE = 1;

    private static long starts;

    private final BlockEntity center;
    private final FormationHost host;
    private final FormationSupport support;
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
    private long lastUse = Long.MIN_VALUE;
    private CompoundTag effectData = new CompoundTag();
    private final ActiveRunes runes = new ActiveRunes();
    /** Energy to take at the next tick, when the runes make it use a part of a tick more. */
    private float energyDue;
    /** A part of an XP the owner is still to get, with some runes. */
    private float xpDue;
    /** Whether the client looked at the runes of the running formation. */
    private boolean knowsRunes;
    /** Grows with each formation that starts or is loaded. */
    private long startOrder;
    private final FormationProtector protector = new FormationProtector(this);
    /** Whether it waits for the energy of a formation that is not in the world now. */
    private boolean paused;
    /** What the running formation does by itself. */
    private FormationTicker ticker = FormationTicker.NONE;

    public FormationRunner(BlockEntity center, FormationHost host, FormationSupport support) {
        this.center = center;
        this.host = host;
        this.support = support;
    }

    @Override
    public Level level() {
        return center.getLevel();
    }

    private BlockPos pos() {
        return center.getBlockPos();
    }

    /** Position of its centre, also while it is off. */
    public BlockPos core() {
        return pos();
    }

    /** The formation helping this one, if any. */
    public FormationProtector protector() {
        return protector;
    }

    // OWNER

    public void setOwner(Player player) {
        owner = player.getUUID();
        refreshOwner();
        sync();
    }

    @Override
    public boolean canBeUsedBy(Player player) {
        return owner == null || owner.equals(player.getUUID());
    }

    public boolean isOwner(UUID player) {
        return player.equals(owner);
    }

    /** Whether the player owns the formation, telling them if not. Without an owner, it goes to the first player. */
    public boolean checkOwner(ServerPlayer player) {
        if (owner == null) {
            setOwner(player);
        }
        if (canBeUsedBy(player)) {
            return true;
        }
        tell(player, Component.translatable("message.ctdmod.formation.not_owner"));
        return false;
    }

    @Nullable
    @Override
    public UUID owner() {
        return owner;
    }

    @Override
    public String ownerName() {
        return ownerName;
    }

    /** Last known level of the owner. */
    public FormationLevel ownerLevel() {
        return ownerLevel;
    }

    @Override
    public Optional<ServerPlayer> onlineOwner() {
        return owner == null ? Optional.empty()
                : Optional.ofNullable(((ServerLevel) level()).getServer().getPlayerList().getPlayer(owner));
    }

    /** Updates what is known of the owner, if they are online. */
    private void refreshOwner() {
        ServerPlayer player = onlineOwner().orElse(null);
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

    // STARTING AND STOPPING

    /** Also known on the client. */
    @Override
    public boolean isActive() {
        return shape != null;
    }

    /** Turns the formation on or off, and tells the player the result. */
    @Override
    public void toggle(ServerPlayer player) {
        if (!checkOwner(player)) {
            return;
        }
        if (isActive()) {
            deactivate();
            CrystalReserve.end(this);
            tell(player, Component.translatable("message.ctdmod.formation.stopped"));
        } else {
            tell(player, activate());
        }
    }

    /** Lets the effect of a running formation use a click on the centre. Returns whether it did, on both sides. */
    public boolean useCenter(Player player) {
        FormationEffect running = isActive() ? effect() : null;
        return running != null && running.useCenter(this, player);
    }

    /** Whether the formation runs and its effect has all it needs. Also works on the client. */
    public boolean isReady() {
        FormationEffect running = isActive() ? effect() : null;
        return running != null && running.isReady(this);
    }

    /** Adds what the effect of a running formation tells a player looking at the centre. */
    public void addEffectInsight(InsightTooltip tooltip) {
        FormationEffect running = isActive() ? effect() : null;
        if (running != null) {
            running.addInsight(this, tooltip);
        }
    }

    public static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    /** The first thing that keeps the formation from starting, if any. Also works on the client. */
    public Optional<Component> problem() {
        if (owner != null && !support.allows(ownerLevel)) {
            return Optional.of(Component.translatable("message.ctdmod.formation.level_too_low",
                    support.minLevel().displayName()));
        }
        if (host.planKey() == null) {
            return Optional.of(host.noPlanMessage());
        }
        Formation planned = plannedFormation();
        if (planned == null) {
            return Optional.of(Component.translatable("message.ctdmod.formation.unknown_plan"));
        }
        if (powerLevel().compareTo(planned.minLevel()) < 0) {
            return Optional.of(Component.translatable("message.ctdmod.formation."
                    + (support.cap(planned.minLevel()) == planned.minLevel() ? "plan_level_too_low" : "needs_flags"),
                    planned.minLevel().displayName()));
        }
        if (findShape(planned).isEmpty()) {
            return Optional.of(Component.translatable(support.missingCornersKey(), maxRadius(planned)));
        }
        if (planned.onePerOwner() && !level().isClientSide()
                && FormationManager.sameOwner(this, planned).findAny().isPresent()) {
            return Optional.of(Component.translatable("message.ctdmod.formation.one_per_owner"));
        }
        return planned.usesEnergy() ? host.energyProblem().filter(missing -> !hasSharedEnergy()) : Optional.empty();
    }

    private boolean hasSharedEnergy() {
        protector.refresh();
        return protector.isActive();
    }

    /** Starts the formation if nothing is missing. Returns what to tell the player. */
    private Component activate() {
        refreshOwner();
        Optional<Component> problem = problem();
        if (problem.isPresent()) {
            return problem.get();
        }
        formation = plannedFormation();
        shape = findShape(formation).orElseThrow();
        if (formation.usesEnergy()) {
            host.startEnergy();
        }
        startOrder = starts++;
        FormationManager.add(level(), this);
        showActive(true);
        lightCorners();
        refreshRunes(formation);
        ticker = formation.effect().start(this);
        playSound(SoundEvents.BEACON_ACTIVATE);
        return Component.translatable("message.ctdmod.formation.started", displayName(), shape.side(), shape.side(),
                needsFuel() ? host.duration() : Component.translatable("message.ctdmod.formation.duration.no_fuel"));
    }

    @Override
    public void deactivate() {
        if (shape == null) {
            return;
        }
        FormationManager.remove(level(), this);
        putOutCorners();
        runes.stop(level(), shape);
        shape = null;
        formation = null;
        paused = false;
        stopTicker();
        showActive(false);
        playSound(SoundEvents.BEACON_DEACTIVATE);
    }

    public void serverTick() {
        boolean check = level().getGameTime() % CHECK_INTERVAL == 0;
        if (check) {
            refreshOwner();
        }
        if (shape == null) {
            return;
        }
        // Without a formation, its datapack was removed since the last save
        if (formation == null) {
            deactivate();
            return;
        }
        if (check) {
            protector.refresh();
        }
        boolean hasEnergy = useNormalEnergy();
        if (check && !canGoOn()) {
            deactivate();
            return;
        }
        if (!hasEnergy) {
            runOut();
            return;
        }
        resume();
        if (check) {
            if (!host.isPermanent()) {
                center.setChanged(); // Saves the energy left. Otherwise the game would save the chunk for nothing
            }
            lightCorners(); // Another formation sharing a corner may have put it out
            refreshRunes(formation);
            runes.tick(this, (ServerLevel) level());
        }
        ticker.tick((ServerLevel) level()); // Last, as it may stop the formation
    }

    /** It has no energy left: stops it, or waits if the formation that feeds it is not in the world. */
    private void runOut() {
        if (!protector.isAway()) {
            deactivate();
        } else if (!paused) {
            paused = true;
            FormationManager.remove(level(), this);
            stopTicker();
        }
    }

    private void resume() {
        if (paused) {
            paused = false;
            FormationManager.add(level(), this);
            ticker = formation.effect().start(this);
        }
    }

    /** Takes the energy of a tick, which depends on the runes. */
    private boolean useNormalEnergy() {
        if (!formation.usesEnergy()) {
            return true;
        }
        energyDue += energyRateOf(formation);
        int ticks = (int) energyDue;
        energyDue -= ticks;
        return takeEnergy(ticks);
    }

    private boolean takeEnergy(int ticks) {
        if (host.useEnergy(ticks) || protector.useEnergy(ticks)) {
            CrystalReserve.end(this);
            return true;
        }
        return CrystalReserve.covers(this);
    }

    /** Whether its energy matters. Also works on the client. */
    public boolean needsFuel() {
        Formation planned = plannedFormation();
        return planned == null || planned.usesEnergy() || host.isPermanent();
    }

    /** How fast the formation of the plan uses its energy, 1 being the normal speed. Also works on the client. */
    public float energyRate() {
        Formation planned = plannedFormation();
        return planned == null ? 1 : energyRateOf(planned);
    }

    private float energyRateOf(Formation planned) {
        return planned.energyUse() * runes.energyRate() * protector.change(RuneValues.LINKED_ENERGY, 1);
    }

    /** Follows the runes on the client, which finds them in the world by itself. */
    public void clientTick() {
        Formation running = isActive() ? plannedFormation() : null;
        if (running == null) {
            runes.clear();
            knowsRunes = false;
        } else if (!knowsRunes || level().getGameTime() % CHECK_INTERVAL == 0) {
            knowsRunes = true;
            refreshRunes(running);
            protector.refresh();
        }
    }

    private void refreshRunes(Formation running) {
        runes.refresh(level(), shape, running.runes(), powerLevel());
    }

    private boolean canGoOn() {
        return support.allows(ownerLevel) && powerLevel().compareTo(formation.minLevel()) >= 0
                && !(formation.onePerOwner() && isOneTooMany())
                && shape.isIntact(level(), support) && shape.radius() <= maxRadius(formation);
    }

    /** Whether the owner runs another one that may only be alone, and that was there first. */
    private boolean isOneTooMany() {
        return FormationManager.sameOwner(this, formation)
                .anyMatch(other -> other instanceof FormationRunner runner && runner.startOrder < startOrder);
    }

    private int maxRadius(Formation of) {
        return of.maxRadius(powerLevel());
    }

    private Optional<FormationShape> findShape(Formation of) {
        return FormationShape.find(level(), pos(), maxRadius(of), support);
    }

    /** The formation of the plan, or {@code null} if there is none or no datapack has it. */
    @Nullable
    private Formation plannedFormation() {
        ResourceKey<Formation> key = host.planKey();
        return key == null ? null : level().registryAccess().registryOrThrow(CTDRegistries.FORMATION).get(key);
    }

    /** What the formation of the plan does, or {@code null} if there is none. Also works on the client. */
    @Nullable
    public FormationEffect effect() {
        Formation planned = plannedFormation();
        return planned == null ? null : planned.effect();
    }

    /** How the formation of the plan looks. Also works on the client. */
    public FormationLook look() {
        Formation planned = plannedFormation();
        return planned == null ? FormationLook.DEFAULT : planned.look();
    }

    /** Name of the formation of the plan. Only call it when there is one. */
    @Override
    public Component displayName() {
        return Formation.displayName(host.planKey());
    }

    private void showActive(boolean active) {
        level().setBlockAndUpdate(pos(), center.getBlockState().setValue(BlockStateProperties.LIT, active));
    }

    private void lightCorners() {
        for (BlockPos corner : shape.corners()) {
            if (level().isLoaded(corner)) {
                support.setLit(level(), corner, true);
            }
        }
    }

    /** Also reaches corners in unloaded chunks, which would otherwise stay lit for ever. */
    private void putOutCorners() {
        shape.corners().forEach(corner -> support.setLit(level(), corner, false));
    }

    private void playSound(SoundEvent sound) {
        level().playSound(null, pos(), sound, SoundSource.BLOCKS, 1f, 1f);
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
    public FormationLevel powerLevel() {
        return support.cap(ownerLevel);
    }

    @Override
    public Optional<ItemGrade> fuelGrade() {
        return host.fuelGrade();
    }

    @Override
    public CompoundTag effectData() {
        return effectData;
    }

    @Override
    public void setEffectData(CompoundTag data) {
        effectData = data;
        sync();
    }

    @Override
    public float efficiency() {
        return MentalLink.efficiency(level(), protector.bondPlaces(), owner, ownerLevel);
    }

    @Override
    public ActiveRunes runes() {
        return runes;
    }

    @Override
    public float protectedValue(ResourceLocation value, float normal) {
        return protector.change(value, normal);
    }

    @Override
    public boolean isCircleHiddenByProtector() {
        return protector.hidesCircle();
    }

    /** Gives XP to the owner, at most once per meditation gain however many players use the formation. */
    @Override
    public void onUsed() {
        long time = level().getGameTime();
        if (time >= lastUse + CultivationSettings.MEDITATION_INTERVAL_TICKS) {
            lastUse = time;
            teachOwner(XP_PER_USE);
        }
    }

    @Override
    public void teachOwner(int xp) {
        xpDue += xp * runes.change(RuneValues.MASTERY, 1, 1);
        int whole = (int) xpDue;
        xpDue -= whole;
        onlineOwner().ifPresent(player -> FormationProgress.addXp(player, whole));
    }

    @Override
    public void useEnergy(int ticks) {
        if (formation.usesEnergy() && !takeEnergy(ticks)) {
            runOut();
        }
    }

    @Override
    public void showHit() {
        sendEvent(EVENT_HIT);
        playSound(SoundEvents.AMETHYST_BLOCK_RESONATE);
    }

    @Override
    public void shatter() {
        List<BlockPos> corners = shape.corners().stream().filter(level()::isLoaded).toList();
        deactivate();
        if (!corners.isEmpty()) {
            level().destroyBlock(Util.getRandom(corners, level().getRandom()), true);
        }
        sendEvent(EVENT_SHATTER);
        playSound(SoundEvents.GLASS_BREAK);
    }

    private void sendEvent(int event) {
        level().blockEvent(pos(), center.getBlockState().getBlock(), event, 0);
    }

    // LIFECYCLE, called by the block entity

    /** Resumes a formation that was running when the chunk was saved. */
    public void onLoad() {
        // It already runs if it was started before the game told about its block
        if (level().isClientSide() || shape == null || formation != null) {
            return;
        }
        formation = plannedFormation();
        if (formation != null) {
            startOrder = starts++;
            FormationManager.add(level(), this);
            ticker = formation.effect().start(this);
        }
    }

    /** The block entity is gone or its chunk is unloaded: the formation is then paused. */
    public void onRemoved() {
        if (level() != null && !level().isClientSide()) {
            FormationManager.remove(level(), this);
            stopTicker();
        }
    }

    private void stopTicker() {
        ticker.stop();
        ticker = FormationTicker.NONE;
    }

    /** The block of the centre was broken. */
    public void onBroken() {
        if (shape != null) {
            putOutCorners();
            runes.stop(level(), shape);
        }
    }

    /** Saves the block entity and sends it to the clients that see it. */
    public void sync() {
        center.setChanged();
        if (level() != null && !level().isClientSide()) {
            level().sendBlockUpdated(pos(), center.getBlockState(), center.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // NBT

    public void save(CompoundTag tag) {
        if (owner != null) {
            tag.putUUID(TAG_OWNER, owner);
        }
        tag.putString(TAG_OWNER_NAME, ownerName);
        tag.putInt(TAG_OWNER_XP, ownerLevel.requiredXp());
        if (shape != null) {
            tag.putInt(TAG_RADIUS, shape.radius());
        }
        if (!effectData.isEmpty()) {
            tag.put(TAG_EFFECT_DATA, effectData.copy());
        }
        protector.save(tag);
    }

    public void load(CompoundTag tag) {
        owner = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
        ownerName = tag.getString(TAG_OWNER_NAME);
        ownerLevel = FormationLevel.fromXp(tag.getInt(TAG_OWNER_XP));
        shape = tag.contains(TAG_RADIUS) ? new FormationShape(pos(), tag.getInt(TAG_RADIUS)) : null;
        effectData = tag.getCompound(TAG_EFFECT_DATA);
        protector.load(tag);
    }
}
