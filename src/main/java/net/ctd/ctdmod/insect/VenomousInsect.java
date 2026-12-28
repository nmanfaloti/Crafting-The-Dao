package net.ctd.ctdmod.insect;

import javax.annotation.Nullable;
import net.ctd.ctdmod.core.definition.CTDInsects;
import net.ctd.ctdmod.herb.HerbStage;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** An insect of the wild, to catch in an {@link InsectJarItem}. The older it is, the larger and the stronger. */
public class VenomousInsect extends PathfinderMob {
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(VenomousInsect.class, EntityDataSerializers.INT);
    private static final String STAGE_TAG = "Stage";
    private static final String KEPT_TAG = "Freed";
    private static final double HEALTH = 6;
    private static final double DAMAGE = 1.5;
    private static final double NOTICES = 7;

    private final InsectKind kind;
    /** One let out of its jar stays. */
    private boolean freed;

    public VenomousInsect(EntityType<? extends VenomousInsect> type, Level level, InsectKind kind) {
        super(type, level);
        this.kind = kind;
        xpReward = 3;
        if (level != null && !level.isClientSide) {
            addGoals();
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.ATTACK_DAMAGE, DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 14).add(Attributes.STEP_HEIGHT, 1);
    }

    /** Not in registerGoals: the kind is not known yet when it runs. */
    private void addGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        if (kind.isFierce()) {
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, near -> distanceToSqr(near) < NOTICES * NOTICES));
        } else {
            goalSelector.addGoal(1, new PanicGoal(this, 1.3));
        }
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public InsectKind kind() {
        return kind;
    }

    // ITS AGE

    public HerbStage stage() {
        return HerbStage.values()[Math.clamp(entityData.get(STAGE), HerbStage.YOUNG.ordinal(), HerbStage.ANCESTRAL.ordinal())];
    }

    public void setStage(HerbStage stage) {
        entityData.set(STAGE, stage.ordinal());
        int rank = InsectSettings.strength(stage);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH * rank);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DAMAGE * rank);
        setHealth(getMaxHealth());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group) {
        int roll = random.nextInt(100);
        setStage(roll < InsectSettings.WILD_ANCESTRAL ? HerbStage.ANCESTRAL
                : roll < InsectSettings.WILD_ANCESTRAL + InsectSettings.WILD_MATURE ? HerbStage.MATURE : HerbStage.YOUNG);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** Puts it back in the world, out of its jar. */
    void free(HerbStage stage) {
        setStage(stage);
        freed = true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !freed && !hasCustomName();
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STAGE, HerbStage.YOUNG.ordinal());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(STAGE_TAG, stage().ordinal());
        tag.putBoolean(KEPT_TAG, freed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(STAGE_TAG)) {
            float health = getHealth();
            setStage(HerbStage.values()[Math.floorMod(tag.getInt(STAGE_TAG), HerbStage.values().length)]);
            setHealth(health);
        }
        freed = tag.getBoolean(KEPT_TAG);
    }

    // ITS LIFE

    /** On the ground of its biomes, at night or in a cave. */
    static boolean canSpawn(EntityType<VenomousInsect> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return Mob.checkMobSpawnRules(type, level, reason, pos, random) && level.getMaxLocalRawBrightness(pos) <= 7 + random.nextInt(4);
    }

    public static void registerSpawns(RegisterSpawnPlacementsEvent event) {
        for (InsectKind kind : InsectKind.values()) {
            event.register(CTDInsects.type(kind), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VenomousInsect::canSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity victim) {
            new Venom(kind, stage()).strike(victim, this);
        }
        return hurt;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    public boolean canFreeze() {
        return kind != InsectKind.ICE_SILKWORM && super.canFreeze();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return kind.isFierce() ? SoundEvents.SILVERFISH_AMBIENT : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState ground) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.12f, 1.2f);
    }
}
