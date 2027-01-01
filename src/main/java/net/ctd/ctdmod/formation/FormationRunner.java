package net.ctd.ctdmod.formation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.formation.breach.BreachRules;
import net.ctd.ctdmod.formation.breach.FormationEye;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.effect.OwnerAlert;
import net.ctd.ctdmod.formation.journal.FormationEventKind;
import net.ctd.ctdmod.formation.journal.FormationJournal;
import net.ctd.ctdmod.formation.journal.LowEnergyWatch;
import net.ctd.ctdmod.formation.rune.ActiveRunes;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.menu.FormationMenu;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
    private static final String TAG_ANCIENT = "Ancient";
    private static final String TAG_RADIUS = "Radius";
    private static final String TAG_HEIGHT = "Height";
    /** Only saved when a structure made it deeper than normal. */
    private static final String TAG_DEPTH = "Depth";
    private static final String TAG_ZONE = "Zone";
    private static final String TAG_CORNER_LOST = "CornerLost";
    private static final String TAG_BREACHED = "Breached";
    private static final String TAG_EFFECT_DATA = "EffectData";
    private static final String TAG_DISPLAY_CHOICES = "DisplayChoices";
    private static final Codec<Map<UUID, DisplayChoice>> DISPLAY_CHOICES_CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, DisplayChoice.CODEC);

    // Block events of the centre, telling the clients what to show
    public static final int EVENT_HIT = 2;
    public static final int EVENT_SHATTER = 3;

    /** Ticks between two checks of the corners and the owner's level. */
    private static final int CHECK_INTERVAL = 20;
    private static final int TICKS_PER_MINUTE = 1200;
    private static final long NEVER = -1;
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
    /** Whether it came with a structure: it belongs to nobody, knows nobody, and needs no energy. */
    private boolean ancient;
    /** The zone of the running formation, or {@code null} while it is off. */
    @Nullable
    private FormationShape shape;
    /** The running formation, or {@code null} while it is off. */
    @Nullable
    private Formation formation;
    private long lastUse = Long.MIN_VALUE;
    private CompoundTag effectData = new CompoundTag();
    /** The players who chose whether to see it. */
    private final Map<UUID, DisplayChoice> displayChoices = new HashMap<>();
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
    private final SharedEnergy sharedEnergy = new SharedEnergy(this);
    private final FormationJournal journal;
    private final LowEnergyWatch lowEnergy = new LowEnergyWatch();
    /** When it lost a corner, if some rune lets it go on without. */
    private long cornerLost = NEVER;
    /** Whether it waits for the energy of a formation that is not in the world now. */
    private boolean paused;
    /** How long an enemy still keeps it from doing anything, in ticks. */
    private int breachedTicks;
    private final FormationEye eye = new FormationEye();
    /** What the running formation does by itself. */
    private FormationTicker ticker = FormationTicker.NONE;

    public FormationRunner(BlockEntity center, FormationHost host, FormationSupport support) {
        this.center = center;
        this.host = host;
        this.support = support;
        journal = new FormationJournal(center::setChanged);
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
        if (ancient) {
            return;
        }
        owner = player.getUUID();
        refreshOwner();
        sync();
    }

    @Override
    public boolean canBeUsedBy(Player player) {
        return !ancient && (owner == null || owner.equals(player.getUUID()));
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

    /** Also known on the client. A breached formation does nothing, but still has its shape. */
    @Override
    public boolean isActive() {
        return shape != null && breachedTicks == 0;
    }

    /** Turns the formation on or off, and tells the player the result. */
    @Override
    public void toggle(ServerPlayer player) {
        if (!checkOwner(player)) {
            return;
        }
        if (isBreached()) {
            tell(player, Component.translatable("message.ctdmod.formation.breached"));
        } else if (isActive()) {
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

    /** Whether a sneaking player opens the screen, instead of taking back what is inside. Also works on the client. */
    boolean opensScreenWhileSneaking() {
        FormationEffect running = isActive() ? effect() : null;
        return running != null && running.opensScreenWhileSneaking(this);
    }

    /** What the owner can ask its effect now. Also works on the client. */
    public Optional<CenterAction> centerAction() {
        FormationEffect running = isActive() ? effect() : null;
        return running == null ? Optional.empty() : running.centerAction(this);
    }

    /** Does what its effect offers now, if anything. */
    void act(ServerPlayer player) {
        if (centerAction().isPresent()) {
            effect().act(this, player);
        }
    }

    /** What the owner can choose for its effect now. Also works on the client. */
    public Optional<CenterAction> setting() {
        FormationEffect running = isActive() ? effect() : null;
        return running == null ? Optional.empty() : running.setting(this);
    }

    /** Takes the next choice for its effect, if there are some. */
    void changeSetting() {
        if (setting().isPresent()) {
            effect().changeSetting(this);
        }
    }

    /** Whether there are crystals to take back. Also works on the client. */
    public boolean hasCrystals() {
        return host.hasCrystals();
    }

    void takeCrystals(ServerPlayer player) {
        host.takeCrystals(player);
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

    /** Adds what gives its energy to the formation, and for how long. */
    public void addEnergyInsight(InsightTooltip tooltip) {
        FormationInsight.addEnergy(this, host, tooltip);
    }

    /** Tells a player something, also in the screen of a formation if they have one open. */
    public static void tell(ServerPlayer player, Component message) {
        if (player.containerMenu instanceof FormationMenu menu) {
            menu.tell(message);
        }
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
        return planned.usesEnergy() && !ancient ? host.energyProblem().filter(missing -> !hasSharedEnergy()) : Optional.empty();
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
        if (formation.usesEnergy() && !ancient) {
            host.startEnergy();
            lowEnergy.start(timeLeft());
        }
        startOrder = starts++;
        begin();
        return Component.translatable("message.ctdmod.formation.started", displayName(), shape.describe(),
                shape.height(),
                needsFuel() ? host.duration() : Component.translatable("message.ctdmod.formation.duration.no_fuel"));
    }

    /** Lets it act: it has its shape, its corners and its energy. */
    private void begin() {
        cornerLost = NEVER;
        FormationManager.add(level(), this);
        FormationGuard.add(this);
        showActive(true);
        lightCorners();
        refreshRunes(formation);
        if (ticker == FormationTicker.NONE) { // Else it only waited for the end of a breach
            ticker = formation.effect().start(this);
        }
        playSound(SoundEvents.BEACON_ACTIVATE);
    }

    /** It does nothing any more, but keeps its shape. */
    private void halt() {
        FormationManager.remove(level(), this);
        FormationGuard.remove(this);
        putOutCorners();
        runes.stop(level(), shape);
        paused = false;
    }

    @Override
    public void deactivate() {
        if (shape == null) {
            return;
        }
        halt();
        stopTicker();
        shape = null;
        formation = null;
        breachedTicks = 0;
        showActive(false);
        playSound(SoundEvents.BEACON_DEACTIVATE);
    }

    // BREACH

    /** Where an enemy can breach it. Only on the server. */
    public FormationEye eye() {
        return eye;
    }

    /** Whether an enemy keeps it from doing anything for now. Also known on the client. */
    public boolean isBreached() {
        return shape != null && breachedTicks > 0;
    }

    /** How long it stays so. Also works on the client. */
    public int breachedSeconds() {
        return Mth.positiveCeilDiv(breachedTicks, SharedConstants.TICKS_PER_SECOND);
    }

    /** Stops a running formation for a while. It then goes on by itself, if it still has its corners. */
    public void breach(int ticks, Player enemy) {
        OwnerAlert.tellEvent(this, FormationEventKind.BREACHED, enemy.getGameProfile().getName());
        halt();
        freezeTicker();
        breachedTicks = ticks;
        showActive(false);
        sync();
        sendEvent(EVENT_SHATTER);
        playSound(SoundEvents.GLASS_BREAK);
    }

    private void endBreach() {
        breachedTicks = 0;
        if (canGoOn()) {
            begin();
            sync();
        } else {
            deactivate();
        }
    }

    /** Its owner ends the breach at once, for some Qi. */
    void repair(ServerPlayer player) {
        if (!isBreached()) {
            return;
        }
        QiPrice price = QiPrice.fixed(player, BreachRules.of(level()).repairQi());
        if (!shape.isIntact(level(), support)) {
            tell(player, Component.translatable(support.missingCornersKey(), maxRadius(formation)));
        } else if (!price.isPayable()) {
            price.refuse();
        } else {
            price.pay();
            endBreach();
            tell(player, Component.translatable("message.ctdmod.formation.repaired"));
        }
    }

    // TICKS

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
        if (breachedTicks > 0) {
            if (breachedTicks == 1) {
                endBreach();
            } else {
                breachedTicks--;
                center.setChanged();
            }
            return;
        }
        if (check) {
            protector.refresh();
            sharedEnergy.refresh();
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
            if (formation.usesEnergy() && !ancient) {
                center.setChanged(); // Saves the energy left. Otherwise the game would save the chunk for nothing
                watchEnergy();
            }
            lightCorners(); // Another formation sharing a corner may have put it out
            refreshRunes(formation);
            runes.tick(this, (ServerLevel) level());
        }
        ticker.tick((ServerLevel) level()); // Last, as it may stop the formation
    }

    /** Tells the owner when only its own energy is left, and not for long. */
    private void watchEnergy() {
        if (!sharedEnergy.isUsed() && !protector.isActive()) {
            lowEnergy.check(this, timeLeft());
        }
    }

    /** How many ticks it can run with its own energy. */
    private float timeLeft() {
        return host.ticksLeft() / energyRate();
    }

    /** It has no energy left: stops it, or waits if the formation that feeds it is not in the world. */
    private void runOut() {
        if (!protector.isAway() && !sharedEnergy.isAwaited()) {
            OwnerAlert.tellEvent(this, FormationEventKind.OUT_OF_ENERGY, "");
            deactivate();
        } else if (!paused) {
            paused = true;
            FormationManager.remove(level(), this);
            stopTicker();
        }
    }

    /** Whether it waits for the energy of a formation that is not in the world now. Only on the server. */
    public boolean isPaused() {
        return paused;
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
        if (ancient || !formation.usesEnergy()) {
            return true;
        }
        energyDue += energyRateOf(formation);
        int ticks = (int) energyDue;
        energyDue -= ticks;
        return takeEnergy(ticks);
    }

    /** Takes what was collected first, then its own energy, then the one of the formation protecting it. */
    private boolean takeEnergy(int ticks) {
        if (sharedEnergy.draw(ticks * formation.crystalTime(powerLevel()))) {
            if (ticks > 0) { // Else nothing shows that there is still some energy
                CrystalReserve.end(this);
            }
            return true;
        }
        if (host.useEnergy(ticks)) {
            sharedEnergy.onOwnEnergyUsed();
            CrystalReserve.end(this);
            return true;
        }
        if (protector.useEnergy(ticks)) {
            CrystalReserve.end(this);
            return true;
        }
        return CrystalReserve.covers(this);
    }

    /** Whether the Qi collected by another formation feeds it before its own energy. Also works on the client. */
    boolean isFedBySource() {
        return sharedEnergy.hasSource();
    }

    /** Gives its own energy to a formation it protects. Returns whether there was enough. */
    boolean giveEnergy(int ticks) {
        return host.useEnergy(ticks) || CrystalReserve.covers(this);
    }

    /** Whether its energy matters. Also works on the client. */
    public boolean needsFuel() {
        Formation planned = plannedFormation();
        return !ancient && (planned == null || planned.usesEnergy());
    }

    /** Adds energy from the Qi of a player, for this many ticks. Returns whether there was room for it. */
    boolean addQi(int ticks) {
        return host.addQi(ticks);
    }

    /** How long it can run with what is inside, as the end of a sentence. */
    Component duration() {
        return host.duration();
    }

    /**
     * How fast the formation of the plan uses its energy, 1 being the speed of a normal one of a novice. Also works on
     * the client.
     */
    public float energyRate() {
        Formation planned = plannedFormation();
        return planned == null ? 1 : energyRateOf(planned);
    }

    private float energyRateOf(Formation planned) {
        return planned.energyUse() * runes.energyRate() * protector.change(RuneValues.LINKED_ENERGY, 1)
                / planned.crystalTime(powerLevel());
    }

    /** Follows the runes and the protected blocks on the client, which finds them in the world by itself. */
    public void clientTick() {
        breachedTicks = Math.max(breachedTicks - 1, Math.min(breachedTicks, 1)); // The server tells when it ends
        Formation running = isActive() ? plannedFormation() : null;
        if (running == null) {
            runes.clear();
            knowsRunes = false;
            FormationGuard.remove(this);
            return;
        }
        FormationGuard.add(this);
        if (!knowsRunes || level().getGameTime() % CHECK_INTERVAL == 0) {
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
                && hasCorners() && (ancient || shape.radius() <= maxRadius(formation)); // A structure may be larger
    }

    /** Whether no corner is missing, or not for too long. */
    private boolean hasCorners() {
        if (shape.isIntact(level(), support)) {
            cornerLost = NEVER;
            return true;
        }
        long now = level().getGameTime();
        if (cornerLost == NEVER) {
            cornerLost = now;
        }
        return now - cornerLost < runes.change(RuneValues.LOST_CORNER, 0, 1) * TICKS_PER_MINUTE;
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
        return FormationShape.find(level(), pos(), maxRadius(of), of.height(powerLevel()), of.zone(),
                support);
    }

    /**
     * The zone to build, when its corners are what keeps it from starting: at the distance of the corners already
     * there, or else the largest it could have. Also works on the client.
     */
    public Optional<FormationShape> missingShape() {
        Formation planned = plannedFormation();
        if (shape != null || planned == null || !support.allows(ownerLevel)
                || powerLevel().compareTo(planned.minLevel()) < 0 || findShape(planned).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(planned.largestZone(pos(), powerLevel()).begun(level(), support));
    }

    /** What its corners are made of. */
    public FormationSupport support() {
        return support;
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

    /** Its name, or a general one while there is no plan. */
    public Component title() {
        return effect() == null ? Component.translatable("gui.ctdmod.formation.title") : displayName();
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

    @Override
    public DisplayChoice displayChoiceOf(Player player) {
        return displayChoices.getOrDefault(player.getUUID(), DisplayChoice.NONE);
    }

    public void setDisplayChoice(Player player, DisplayChoice choice) {
        displayChoices.put(player.getUUID(), choice);
        sync();
    }

    @Override
    public FormationJournal journal() {
        return journal;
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
        if (!ancient && formation.usesEnergy() && !takeEnergy(ticks)) {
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
        if (!corners.isEmpty()) {
            OwnerAlert.tellEvent(this, FormationEventKind.CORNER_SHATTERED, "");
        }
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
            shape = shape.as(formation.zone()); // It may have been saved before the zones had a form
            startOrder = starts++;
            if (breachedTicks > 0) {
                return;
            }
            FormationManager.add(level(), this);
            FormationGuard.add(this);
            ticker = formation.effect().start(this);
        }
    }

    /** The block entity is gone or its chunk is unloaded: the formation is then paused. */
    public void onRemoved() {
        if (level() == null) {
            return;
        }
        FormationGuard.remove(this);
        if (!level().isClientSide()) {
            FormationManager.remove(level(), this);
            stopTicker();
        }
    }

    private void stopTicker() {
        ticker.stop();
        ticker = FormationTicker.NONE;
        sharedEnergy.forget();
    }

    private void freezeTicker() {
        if (ticker.freeze()) {
            sharedEnergy.forget();
        } else {
            stopTicker();
        }
    }

    /** What the running formation does by itself, on the server. */
    public FormationTicker ticker() {
        return ticker;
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
        if (ancient) {
            tag.putBoolean(TAG_ANCIENT, true);
        }
        if (shape != null) {
            tag.putInt(TAG_RADIUS, shape.radius());
            tag.putInt(TAG_HEIGHT, shape.height());
            if (shape.depth() != FormationShape.NORMAL_DEPTH) {
                tag.putInt(TAG_DEPTH, shape.depth());
            }
            tag.putString(TAG_ZONE, shape.form().getSerializedName());
            tag.putLong(TAG_CORNER_LOST, cornerLost);
            tag.putInt(TAG_BREACHED, breachedTicks);
        }
        if (!effectData.isEmpty()) {
            tag.put(TAG_EFFECT_DATA, effectData.copy());
        }
        if (!displayChoices.isEmpty()) {
            tag.put(TAG_DISPLAY_CHOICES, DISPLAY_CHOICES_CODEC.encodeStart(NbtOps.INSTANCE, displayChoices)
                    .getOrThrow());
        }
        journal.save(tag);
        lowEnergy.save(tag);
        protector.save(tag);
        sharedEnergy.save(tag);
    }

    public void load(CompoundTag tag) {
        owner = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
        ownerName = tag.getString(TAG_OWNER_NAME);
        ownerLevel = FormationLevel.fromXp(tag.getInt(TAG_OWNER_XP));
        ancient = tag.getBoolean(TAG_ANCIENT);
        shape = tag.contains(TAG_RADIUS) ? loadShape(tag) : null;
        cornerLost = tag.contains(TAG_CORNER_LOST) ? tag.getLong(TAG_CORNER_LOST) : NEVER;
        breachedTicks = tag.getInt(TAG_BREACHED);
        effectData = tag.getCompound(TAG_EFFECT_DATA);
        displayChoices.clear();
        DISPLAY_CHOICES_CODEC.parse(NbtOps.INSTANCE, tag.getCompound(TAG_DISPLAY_CHOICES)).result()
                .ifPresent(displayChoices::putAll);
        journal.load(tag);
        lowEnergy.load(tag);
        protector.load(tag);
        sharedEnergy.load(tag);
    }

    private FormationShape loadShape(CompoundTag tag) {
        int height = tag.contains(TAG_HEIGHT) ? tag.getInt(TAG_HEIGHT) : FormationShape.LOWEST_HEIGHT;
        ZoneForm form = ZoneForm.CODEC.byName(tag.getString(TAG_ZONE), ZoneForm.ROUND);
        int depth = tag.contains(TAG_DEPTH) ? tag.getInt(TAG_DEPTH) : FormationShape.NORMAL_DEPTH;
        return new FormationShape(pos(), tag.getInt(TAG_RADIUS), height, depth, form);
    }
}
