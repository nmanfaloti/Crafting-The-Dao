package net.ctd.ctdmod.formation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;
import net.ctd.ctdmod.CTDMod;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.formation.breach.BreachRules;
import net.ctd.ctdmod.formation.breach.FormationEye;
import net.ctd.ctdmod.formation.brief.BriefCenter;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.effect.OwnerAlert;
import net.ctd.ctdmod.formation.fusion.FusionLink;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.formation.journal.FormationEventKind;
import net.ctd.ctdmod.formation.journal.FormationJournal;
import net.ctd.ctdmod.formation.journal.LowEnergyWatch;
import net.ctd.ctdmod.formation.rune.ActiveRunes;
import net.ctd.ctdmod.formation.rune.RuneCombination;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.sect.SectRegistry;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.formation.VoidStoneItem;
import net.ctd.ctdmod.menu.FormationMenu;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.dimension.DimensionType;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Runs the formation of a block entity standing at its centre: knows its owner, starts it, checks its corners and
 * stops it. Shared by every {@link FormationSupport}; the {@link FormationHost} brings the plan and the energy.
 * <p>
 * The block of the centre must have the {@code LIT} state, which shows whether the formation runs.
 */
public final class FormationRunner implements ActiveFormation {
    /** Dimensions where no formation runs. */
    public static final TagKey<DimensionType> NO_FORMATIONS = TagKey.create(Registries.DIMENSION_TYPE,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "no_formations"));
    private static final String TAG_OWNER = "Owner";
    private static final String TAG_OWNER_NAME = "OwnerName";
    private static final String TAG_OWNER_XP = "OwnerXp";
    private static final String TAG_OWNER_TAUGHT = "OwnerTaught";
    private static final String TAG_ANCIENT = "Ancient";
    private static final String TAG_RADIUS = "Radius";
    private static final String TAG_HEIGHT = "Height";
    /** Only saved when a structure made it deeper than normal. */
    private static final String TAG_DEPTH = "Depth";
    private static final String TAG_ZONE = "Zone";
    private static final String TAG_MARGIN = "ZoneMargin";
    private static final String TAG_CORNER_LOST = "CornerLost";
    private static final String TAG_BREACHED = "Breached";
    private static final String TAG_EFFECT_DATA = "EffectData";
    private static final String TAG_GIVEN_NAME = "GivenName";
    private static final String TAG_DISPLAY_CHOICES = "DisplayChoices";
    private static final Codec<Map<UUID, DisplayChoice>> DISPLAY_CHOICES_CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, DisplayChoice.CODEC);

    // Block events of the centre, telling the clients what to show
    public static final int EVENT_HIT = 2;
    public static final int EVENT_SHATTER = 3;

    /** Ticks between two checks of the corners and the owner's level. */
    private static final int CHECK_INTERVAL = 20;
    private static final int TICKS_PER_MINUTE = 1200;
    /** Ticks between two times the list of its owner is told about it. */
    private static final int SECT_INTERVAL = 100;
    private static final long NEVER = -1;
    private static final int XP_PER_USE = 1;

    private static long starts;

    private final BlockEntity center;
    /** The same centre when it is only drawn in the air, for a moment. */
    @Nullable
    private final BriefCenter brief;
    private final FormationHost host;
    private final FormationSupport support;
    @Nullable
    private UUID owner;
    /** Kept to show it while the owner is offline. Empty if unknown. */
    private String ownerName = "";
    private FormationLevel ownerLevel = FormationLevel.NOVICE;
    /** False for one laid before formations had to be discovered, until its owner learns it. */
    private boolean ownerTaught = true;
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
    /** The name its owner gave it, or an empty text. */
    private String givenName = "";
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
    /** The last plan looked for, and its formation. */
    @Nullable
    private ResourceKey<Formation> plannedKey;
    @Nullable
    private Formation planned;
    private final FormationProtector protector = new FormationProtector(this);
    private final SharedEnergy sharedEnergy = new SharedEnergy(this);
    private final FusionLink fusion = new FusionLink(this);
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
        this.brief = center instanceof BriefCenter drawn ? drawn : null;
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

    @Override
    public BlockPos core() {
        return pos();
    }

    /** The formation helping this one, if any. */
    public FormationProtector protector() {
        return protector;
    }

    /** What it does with another formation, if they are merged. */
    public FusionLink fusion() {
        return fusion;
    }

    // OWNER

    public void setOwner(Player player) {
        if (ancient) {
            return;
        }
        owner = player.getUUID();
        refreshOwner();
        sync();
        tellSect();
    }

    /** Lets its owner find it in their list, also once it is not loaded any more. */
    private void tellSect() {
        if (isBrief()) {
            return;
        }
        SectRegistry.of(((ServerLevel) level()).getServer()).update(this);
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
        if (!ownerTaught) {
            teachOldOwner(player);
        }
        String name = player.getGameProfile().getName();
        FormationLevel mastery = FormationProgress.levelOf(player);
        if (mastery != ownerLevel || !name.equals(ownerName)) {
            ownerLevel = mastery;
            ownerName = name;
            sync();
        }
    }

    private void teachOldOwner(ServerPlayer player) {
        if (planKey() != null) {
            FormationKnowledge.learn(player, planKey());
        }
        ownerTaught = true;
        saveLater();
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
        if (owner == null) {
            setOwner(player);
        }
        if (!FormationFriends.checkRight(this, player, GuestRight.COMMAND)) {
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

    /**
     * Lets the effect use a click on the centre: always for a Void Stone, else only while it runs. Returns whether it
     * did, on both sides.
     */
    public boolean useCenter(Player player) {
        boolean canUse = isActive() || player.getMainHandItem().getItem() instanceof VoidStoneItem;
        FormationEffect used = canUse ? effect() : null;
        return used != null && used.useCenter(this, player);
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

    /** The order given to what guards it, if its effect takes some. Also works on the client. */
    public Optional<CenterAction> order() {
        FormationEffect running = isActive() ? effect() : null;
        return running == null ? Optional.empty() : running.order(this);
    }

    /** Gives the next order, if there are some. Returns why it is not the one the player expects, if so. */
    Optional<Component> changeOrder(ServerPlayer player) {
        return order().isPresent() ? effect().changeOrder(this, player) : Optional.empty();
    }

    /** Whether there are crystals to take back. Also works on the client. */
    public boolean hasCrystals() {
        return host.hasCrystals();
    }

    void takeCrystals(ServerPlayer player) {
        host.takeCrystals(player);
    }

    /** Whether its plan is an item that is put inside. Also works on the client. */
    public boolean keepsPlan() {
        return host.keepsPlan();
    }

    /** Whether there is a plan to take back now: a breach has to end first. Also works on the client. */
    public boolean canTakePlan() {
        return host.hasPlan() && !isBreached();
    }

    void takePlan(ServerPlayer player) {
        if (canTakePlan()) {
            host.takePlan(player);
        }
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
        if (level().dimensionTypeRegistration().is(NO_FORMATIONS)) {
            return Optional.of(Component.translatable("message.ctdmod.formation.no_formations_here"));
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
        fusion.enter();
        showActive(true);
        lightCorners();
        refreshRunes(formation);
        if (ticker == FormationTicker.NONE) { // Else it only waited for the end of a breach
            startTicker();
        }
        playSound(SoundEvents.BEACON_ACTIVATE);
    }

    /** It does nothing any more, but keeps its shape. */
    private void halt() {
        fusion.leave();
        FormationManager.remove(level(), this);
        paused = false;
        if (isBrief()) {
            return;
        }
        FormationGuard.remove(this);
        putOutCorners();
        runes.stop(level(), shape);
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
        if (brief != null) {
            brief.onOver();
        } else {
            showActive(false);
        }
        playSound(SoundEvents.BEACON_DEACTIVATE);
    }

    // FOR A MOMENT ONLY

    /** Whether a skill drew it for a moment: it has no block, no energy, no runes, and nothing of it is saved. */
    public boolean isBrief() {
        return brief != null;
    }

    /** Whose it is, before it acts. It has the lowest level that can have its formation, whatever theirs is. */
    public void drawnBy(ServerPlayer caster) {
        owner = caster.getUUID();
        ownerName = caster.getGameProfile().getName();
        ownerLevel = plannedFormation().minLevel();
    }

    /** Lets it act, until it is turned off. */
    public void beginBriefly(FormationShape where) {
        formation = plannedFormation();
        shape = where;
        FormationManager.add(level(), this);
        startTicker();
        playSound(SoundEvents.BEACON_ACTIVATE);
    }

    /** Its tick: only what it does. */
    public void tickBriefly() {
        ticker.tick((ServerLevel) level());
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
        if (Math.floorMod(level().getGameTime() + pos().hashCode(), SECT_INTERVAL) == 0) {
            tellSect(); // Not all of them in the same tick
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
            RuneCombination.discover(this);
            runes.tick(this, (ServerLevel) level());
        }
        fusion.tick((ServerLevel) level());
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

    /** How many minutes it can run with its own energy, rounded up. */
    public int minutesLeft() {
        return Mth.positiveCeilDiv((int) timeLeft(), TICKS_PER_MINUTE);
    }

    /** It has no energy left: stops it, or waits if the formation that feeds it is not in the world. */
    private void runOut() {
        if (!protector.isAway() && !sharedEnergy.isAwaited()) {
            OwnerAlert.tellEvent(this, FormationEventKind.OUT_OF_ENERGY, "");
            deactivate();
        } else if (!paused) {
            paused = true;
            fusion.leave();
            sync();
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
            fusion.enter();
            startTicker();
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
    public boolean isFedBySource() {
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
                * fusion.energyUse()
                / planned.crystalTime(powerLevel());
    }

    /** Follows the runes and the protected blocks on the client, which finds them in the world by itself. */
    public void clientTick() {
        breachedTicks = Math.max(breachedTicks - 1, Math.min(breachedTicks, 1)); // The server tells when it ends
        if (isBrief()) {
            return;
        }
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
        runes.refresh(level(), shape, running.runes(), powerLevel(), running.look());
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
                of.zoneMargin(), support);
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

    /**
     * The zone it has, or would have once turned on or built. Empty without a plan its owner can use. Also works on the
     * client.
     */
    public Optional<FormationShape> expectedShape() {
        return shape != null ? Optional.of(shape)
                : missingShape().or(() -> Optional.ofNullable(plannedFormation()).flatMap(this::findShape));
    }

    /** How many runes can act at once in it, 0 if it has no use for any. Also works on the client. */
    public int runeSlotCount() {
        Formation planned = plannedFormation();
        return planned == null || planned.runes().effects().isEmpty() ? 0 : planned.runes().slotsAt(powerLevel());
    }

    /** What its corners are made of. */
    public FormationSupport support() {
        return support;
    }

    /** The plan, or {@code null} if there is none. Also works on the client. */
    @Nullable
    public ResourceKey<Formation> planKey() {
        return host.planKey();
    }

    /** The formation of the plan, or {@code null} if there is none or no datapack has it. */
    @Nullable
    private Formation plannedFormation() {
        ResourceKey<Formation> key = host.planKey();
        if (key != plannedKey) { // Asked many times for each image, but it hardly ever changes
            planned = key == null ? null : level().registryAccess().registryOrThrow(CTDRegistries.FORMATION).get(key);
            plannedKey = key;
        }
        return planned;
    }

    /** What the formation of the plan does, or {@code null} if there is none. Also works on the client. */
    @Nullable
    public FormationEffect effect() {
        Formation planned = plannedFormation();
        return planned == null ? null : planned.effect();
    }

    /** How the formation of the plan looks. Also works on the client. */
    @Override
    public FormationLook look() {
        Formation planned = plannedFormation();
        return planned == null ? FormationLook.DEFAULT : planned.look();
    }

    /** Name of the formation of the plan. Only call it when there is one. */
    @Override
    public Component displayName() {
        return Formation.displayName(host.planKey());
    }

    @Override
    public Component givenName() {
        return givenName.isEmpty() ? displayName() : Component.literal(givenName);
    }

    /** Its name as a player sees it. */
    public Component nameFor(Player viewer) {
        return FormationFriends.isFriend(this, viewer) ? givenName() : displayName();
    }

    /** @param name empty for its usual one */
    public void setGivenName(String name) {
        if (!name.equals(givenName)) {
            givenName = name;
            sync();
        }
    }

    /** Its name as a player sees it, or a general one while there is no plan. */
    public Component titleFor(Player viewer) {
        return effect() == null ? Component.translatable("gui.ctdmod.formation.title") : nameFor(viewer);
    }

    private void showActive(boolean active) {
        level().setBlockAndUpdate(pos(), FormationSupport.lit(center.getBlockState(), active, look()));
    }

    private void lightCorners() {
        for (BlockPos corner : shape.corners()) {
            if (level().isLoaded(corner)) {
                support.setLit(level(), corner, true, look());
            }
        }
    }

    /** Also reaches corners in unloaded chunks, which would otherwise stay lit for ever. */
    private void putOutCorners() {
        shape.corners().forEach(corner -> support.setLit(level(), corner, false, look()));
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
        if (isBrief()) {
            return;
        }
        xpDue += xp * runes.change(RuneValues.MASTERY, 1, 1);
        int whole = (int) xpDue;
        xpDue -= whole;
        onlineOwner().ifPresent(player -> FormationProgress.addXp(player, whole));
    }

    @Override
    public void useEnergy(int ticks) {
        if (!ancient && !isBrief() && formation.usesEnergy() && !takeEnergy(ticks)) {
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
        if (isBrief()) {
            sendEvent(EVENT_SHATTER);
            playSound(SoundEvents.GLASS_BREAK);
            deactivate();
            return;
        }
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
        if (brief != null) {
            brief.tell(event);
            return;
        }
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
            shape = shape.as(formation.zone(), formation.zoneMargin()); // It may have been saved with older ones
            startOrder = starts++;
            if (breachedTicks > 0) {
                return;
            }
            FormationManager.add(level(), this);
            FormationGuard.add(this);
            fusion.enter();
            startTicker();
        }
    }

    /** The block entity is gone or its chunk is unloaded: the formation is then paused. */
    public void onRemoved() {
        if (level() == null) {
            return;
        }
        FormationGuard.remove(this);
        if (!level().isClientSide()) {
            fusion.leave();
            FormationManager.remove(level(), this);
            stopTicker();
        }
    }

    private void startTicker() {
        ticker = formation.effect().start(this);
        level().invalidateCapabilities(pos());
    }

    private void stopTicker() {
        ticker.stop();
        ticker = FormationTicker.NONE;
        level().invalidateCapabilities(pos());
        sharedEnergy.forget();
    }

    private void freezeTicker() {
        if (ticker.freeze()) {
            sharedEnergy.forget();
        } else {
            stopTicker();
        }
    }

    /** What hoppers and pipes can use from a side of its centre, or {@code null} if there is nothing. */
    @Nullable
    public IItemHandler items(@Nullable Direction side) {
        return isActive() ? ticker.items(side) : null;
    }

    /** What the running formation does by itself, on the server. */
    public FormationTicker ticker() {
        return ticker;
    }

    /** The block of the centre was broken. */
    public void onBroken() {
        SectRegistry.of(((ServerLevel) level()).getServer()).remove(this);
        if (shape != null) {
            putOutCorners();
            runes.stop(level(), shape);
        }
    }

    /** Saves the block entity and sends it to the clients that see it. */
    /** Something changed that players do not see. */
    public void saveLater() {
        center.setChanged();
    }

    public void sync() {
        saveLater();
        if (brief != null) {
            brief.sync();
        } else if (level() != null && !level().isClientSide()) {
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
        tag.putBoolean(TAG_OWNER_TAUGHT, ownerTaught);
        if (ancient) {
            tag.putBoolean(TAG_ANCIENT, true);
        }
        if (shape != null) {
            saveShape(shape, tag);
            tag.putLong(TAG_CORNER_LOST, cornerLost);
            tag.putInt(TAG_BREACHED, breachedTicks);
        }
        if (!givenName.isEmpty()) {
            tag.putString(TAG_GIVEN_NAME, givenName);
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
        fusion.save(tag);
    }

    public void load(CompoundTag tag) {
        owner = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
        ownerName = tag.getString(TAG_OWNER_NAME);
        ownerLevel = FormationLevel.fromXp(tag.getInt(TAG_OWNER_XP));
        ownerTaught = owner == null || tag.getBoolean(TAG_OWNER_TAUGHT);
        ancient = tag.getBoolean(TAG_ANCIENT);
        shape = tag.contains(TAG_RADIUS) ? loadShape(pos(), tag) : null;
        cornerLost = tag.contains(TAG_CORNER_LOST) ? tag.getLong(TAG_CORNER_LOST) : NEVER;
        breachedTicks = tag.getInt(TAG_BREACHED);
        givenName = tag.getString(TAG_GIVEN_NAME);
        CompoundTag data = tag.getCompound(TAG_EFFECT_DATA);
        // What was found from the same data stays known
        if (!data.equals(effectData)) {
            effectData = data;
        }
        displayChoices.clear();
        DISPLAY_CHOICES_CODEC.parse(NbtOps.INSTANCE, tag.getCompound(TAG_DISPLAY_CHOICES)).result()
                .ifPresent(displayChoices::putAll);
        journal.load(tag);
        lowEnergy.load(tag);
        protector.load(tag);
        sharedEnergy.load(tag);
        fusion.load(tag);
    }

    /** Writes a zone as the one of a running formation. */
    public static void saveShape(FormationShape shape, CompoundTag tag) {
        tag.putInt(TAG_RADIUS, shape.radius());
        tag.putInt(TAG_HEIGHT, shape.height());
        if (shape.depth() != FormationShape.NORMAL_DEPTH) {
            tag.putInt(TAG_DEPTH, shape.depth());
        }
        tag.putString(TAG_ZONE, shape.form().getSerializedName());
        tag.putInt(TAG_MARGIN, shape.margin());
    }

    /** Reads what {@link #saveShape} wrote. */
    public static FormationShape loadShape(BlockPos core, CompoundTag tag) {
        int height = tag.contains(TAG_HEIGHT) ? tag.getInt(TAG_HEIGHT) : FormationShape.LOWEST_HEIGHT;
        ZoneForm form = ZoneForm.CODEC.byName(tag.getString(TAG_ZONE), ZoneForm.ROUND);
        int depth = tag.contains(TAG_DEPTH) ? tag.getInt(TAG_DEPTH) : FormationShape.NORMAL_DEPTH;
        return new FormationShape(core, tag.getInt(TAG_RADIUS), height, depth, form, tag.getInt(TAG_MARGIN));
    }
}
