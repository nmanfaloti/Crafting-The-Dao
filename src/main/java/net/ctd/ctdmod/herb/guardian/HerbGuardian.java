package net.ctd.ctdmod.herb.guardian;

import java.util.Optional;
import javax.annotation.Nullable;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.Stuns;
import net.ctd.ctdmod.core.definition.CTDGuardians;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.insect.InsectKind;
import net.ctd.ctdmod.insect.Venom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * A beast that lives by a strong wild herb. It lies there, and attacks who comes near; one who sneaks can come closer. It does
 * not go far from it, unless the herb is stolen: then it hunts the thief for a while, and leaves.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public class HerbGuardian extends PathfinderMob {
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(HerbGuardian.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LYING = SynchedEntityData.defineId(HerbGuardian.class, EntityDataSerializers.BOOLEAN);
    private static final String STAGE_TAG = "Stage";
    private static final String HERB_TAG = "Herb";
    private static final String LOST_TAG = "LostHerb";
    private static final int SECOND = 20;
    /** Seconds without moving before it lies down. */
    private static final int LIES_AFTER = 3;

    private final GuardianKind kind;
    /** Where its herb is, as long as it has one. */
    @Nullable
    private BlockPos herb;
    /** Once its herb is gone, it can go away. */
    private boolean lostHerb;
    private int rage;
    private int still;
    private final GuardianPower power;
    /** On the client: ticks since it began to gather its strength, or less than 0. */
    private int gathering = -1;

    public HerbGuardian(EntityType<? extends HerbGuardian> type, Level level, GuardianKind kind) {
        super(type, level);
        this.kind = kind;
        power = new GuardianPower(this);
        xpReward = 20;
        if (kind == GuardianKind.EMBER_LION) {
            setPathfindingMalus(PathType.LAVA, 8);
            setPathfindingMalus(PathType.DANGER_FIRE, 0);
            setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
        }
        if (level != null && !level.isClientSide) {
            addGoals();
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, GuardianSettings.health(HerbStage.YOUNG))
                .add(Attributes.ATTACK_DAMAGE, GuardianSettings.damage(HerbStage.YOUNG)).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.STEP_HEIGHT, 1);
    }

    /** Not in registerGoals: the kind is not known yet when it runs. */
    private void addGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, power);
        if (kind == GuardianKind.WHITE_TIGER || kind == GuardianKind.FROST_WOLF) {
            goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.42f));
        }
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6, 0.0008f));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 14));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false, this::isIntruder));
    }

    public GuardianKind kind() {
        return kind;
    }

    // ITS HERB

    /** Puts one beside a herb that has just grown in the wild; nothing if there is no room. */
    public static void settle(WorldGenLevel level, BlockPos herb, GuardianKind kind, HerbStage stage, RandomSource random) {
        HerbGuardian guardian = CTDGuardians.type(kind).create(level.getLevel());
        if (guardian == null) {
            return;
        }
        guardian.setStage(stage);
        for (BlockPos near : BlockPos.randomBetweenClosed(random, 24, herb.getX() - 3, herb.getY() - 1, herb.getZ() - 3, herb.getX() + 3, herb.getY() + 1, herb.getZ() + 3)) {
            guardian.moveTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5, random.nextFloat() * 360, 0);
            if (level.getBlockState(near.below()).isFaceSturdy(level, near.below(), Direction.UP)
                    && level.getFluidState(near).isEmpty() && level.noCollision(guardian.getBoundingBox())) {
                guardian.guard(herb);
                level.addFreshEntity(guardian);
                return;
            }
        }
        guardian.discard();
    }

    public void guard(BlockPos herb) {
        this.herb = herb.immutable();
        restrictTo(this.herb, GuardianSettings.ROAMS);
    }

    /** It stays by its herb in peace only: an enemy is chased farther, see {@link GuardianSettings#CHASES}. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (getTarget() != null) {
            clearRestriction();
        } else if (herb != null) {
            restrictTo(herb, GuardianSettings.ROAMS);
        }
    }

    public Optional<BlockPos> herb() {
        return Optional.ofNullable(herb);
    }

    /** Whether this player is too close to its herb. */
    private boolean isIntruder(LivingEntity player) {
        double notices = player.isCrouching() ? GuardianSettings.NOTICES_SNEAKING : GuardianSettings.NOTICES;
        return herb != null && player.distanceToSqr(herb.getCenter()) < notices * notices;
    }

    @SubscribeEvent
    public static void onHerbCut(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getState().getBlock() instanceof HerbBlock && !event.getPlayer().hasInfiniteMaterials()) {
            level.getEntitiesOfClass(HerbGuardian.class, event.getPlayer().getBoundingBox().inflate(GuardianSettings.SEES_THEFT),
                    guardian -> event.getPos().equals(guardian.herb)).forEach(guardian -> guardian.hunt(event.getPlayer()));
        }
    }

    private void hunt(Player thief) {
        rage = GuardianSettings.RAGE;
        clearRestriction();
        setTarget(thief);
        playSound(getAmbientSound(), 1.6f, 0.7f);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (rage > 0) {
            rage--;
        }
        if (tickCount % SECOND != 0) {
            return;
        }
        if (herb != null && level().isLoaded(herb) && !(level().getBlockState(herb).getBlock() instanceof HerbBlock)) {
            herb = null;
            lostHerb = true;
            clearRestriction();
        }
        if (herb != null && getTarget() != null && rage == 0 && distanceToSqr(herb.getCenter()) > GuardianSettings.CHASES * GuardianSettings.CHASES) {
            setTarget(null);
            setLastHurtByMob(null);
        }
        if (getTarget() == null) {
            heal(GuardianSettings.HEALS);
        }
        still = getTarget() == null && getNavigation().isDone() && onGround() ? still + 1 : 0;
        entityData.set(LYING, still >= LIES_AFTER);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return isFree();
    }

    @Override
    public boolean isPersistenceRequired() {
        return !isFree();
    }

    private boolean isFree() {
        return lostHerb && !hasCustomName();
    }

    // ITS GREAT BLOW

    public GuardianPower power() {
        return power;
    }

    /** On the client: it begins to gather its strength. */
    public void gather() {
        if (gathering < 0) {
            gathering = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (gathering >= 0 && ++gathering > GuardianSettings.GATHERS + kind.lasts()) {
            gathering = -1;
        }
    }

    /** How far it is drawn back for its great blow, 0 to 1; below 0 while it gives it, down to -1. */
    public float drawnBack(float partialTick) {
        float now = gathering + partialTick;
        if (gathering < 0) {
            return 0;
        }
        if (now < GuardianSettings.GATHERS) {
            return Mth.sin(Mth.HALF_PI * now / GuardianSettings.GATHERS);
        }
        float given = (now - GuardianSettings.GATHERS) / kind.lasts();
        return -Mth.clamp(Math.min(given * 8, (1 - given) * 4), 0, 1);
    }

    // ITS STRENGTH

    public HerbStage stage() {
        return HerbStage.values()[Math.clamp(entityData.get(STAGE), HerbStage.YOUNG.ordinal(), HerbStage.ANCESTRAL.ordinal())];
    }

    /** As strong as its herb. */
    public void setStage(HerbStage stage) {
        entityData.set(STAGE, stage.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(GuardianSettings.health(stage));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(GuardianSettings.damage(stage));
        setHealth(getMaxHealth());
    }

    /** Whether it lies at rest. */
    public boolean isLying() {
        return entityData.get(LYING);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity victim) {
            switch (kind) {
                case WHITE_TIGER -> victim.knockback(0.6, getX() - victim.getX(), getZ() - victim.getZ());
                case JADE_SERPENT -> new Venom(InsectKind.BLACK_SCORPION, stage()).strike(victim, this);
                case FROST_WOLF -> {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, GuardianSettings.COLD_TICKS), this);
                    if (victim.canFreeze()) {
                        victim.setTicksFrozen(victim.getTicksFrozen() + GuardianSettings.COLD_TICKS);
                    }
                }
                case THUNDER_QILIN -> {
                    if (random.nextFloat() < GuardianSettings.STUN_CHANCE) {
                        Stuns.stun(victim, GuardianSettings.STUN_TICKS);
                        playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7f, 1.5f);
                    }
                }
                case EMBER_LION -> victim.igniteForSeconds(GuardianSettings.FIRE_SECONDS);
            }
        }
        return hurt;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || kind == GuardianKind.THUNDER_QILIN && source.is(DamageTypeTags.IS_LIGHTNING);
    }

    @Override
    public boolean canFreeze() {
        return kind != GuardianKind.FROST_WOLF && super.canFreeze();
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !(kind == GuardianKind.JADE_SERPENT && effect.is(MobEffects.POISON)) && super.canBeAffected(effect);
    }

    // SAVED

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STAGE, HerbStage.YOUNG.ordinal());
        builder.define(LYING, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(STAGE_TAG, stage().ordinal());
        tag.putBoolean(LOST_TAG, lostHerb);
        if (herb != null) {
            tag.put(HERB_TAG, NbtUtils.writeBlockPos(herb));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(STAGE_TAG)) {
            float health = getHealth();
            setStage(HerbStage.values()[Math.floorMod(tag.getInt(STAGE_TAG), HerbStage.values().length)]);
            setHealth(health);
        }
        lostHerb = tag.getBoolean(LOST_TAG);
        NbtUtils.readBlockPos(tag, HERB_TAG).ifPresent(this::guard);
    }

    // SOUNDS

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (kind) {
            case WHITE_TIGER -> SoundEvents.POLAR_BEAR_WARNING;
            case JADE_SERPENT -> SoundEvents.CAT_HISS;
            case FROST_WOLF -> SoundEvents.WOLF_GROWL;
            case THUNDER_QILIN -> SoundEvents.CAMEL_DASH_READY;
            case EMBER_LION -> SoundEvents.RAVAGER_AMBIENT;
        };
    }

    /** Low voices, for large beasts. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75f;
    }

    /** Only an angry beast is heard often. */
    @Override
    public int getAmbientSoundInterval() {
        return getTarget() == null ? 400 : 120;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (kind) {
            case WHITE_TIGER -> SoundEvents.POLAR_BEAR_HURT;
            case JADE_SERPENT -> SoundEvents.SILVERFISH_HURT;
            case FROST_WOLF -> SoundEvents.WOLF_HURT;
            case THUNDER_QILIN -> SoundEvents.CAMEL_HURT;
            case EMBER_LION -> SoundEvents.RAVAGER_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (kind) {
            case WHITE_TIGER -> SoundEvents.POLAR_BEAR_DEATH;
            case JADE_SERPENT -> SoundEvents.SILVERFISH_DEATH;
            case FROST_WOLF -> SoundEvents.WOLF_DEATH;
            case THUNDER_QILIN -> SoundEvents.CAMEL_DEATH;
            case EMBER_LION -> SoundEvents.RAVAGER_DEATH;
        };
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState ground) {
        if (kind != GuardianKind.JADE_SERPENT) {
            playSound(SoundEvents.POLAR_BEAR_STEP, 0.15f, 0.9f);
        }
    }
}
