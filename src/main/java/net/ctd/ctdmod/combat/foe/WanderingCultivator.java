package net.ctd.ctdmod.combat.foe;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StyleManualItem;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.registries.DeferredItem;

/** Someone who walks the world to measure themself with others: they fight by the rules, the movements and the styles of the players. */
public final class WanderingCultivator extends PathfinderMob implements CombatFoe {
    private static final EntityDataAccessor<Integer> SKILL = SynchedEntityData.defineId(WanderingCultivator.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(WanderingCultivator.class, EntityDataSerializers.STRING);
    /** What they strike with, by weapon. */
    private static final List<DeferredItem<SpiritWeaponItem>> WEAPONS = List.of(ForgeWeapons.MORTAL_SWORD, ForgeWeapons.MORTAL_SPEAR, ForgeWeapons.MORTAL_GAUNTLETS);
    /** Like the blow of a player, it does not depend on the difficulty. */
    private static final ResourceKey<DamageType> DUEL = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "duel"));
    private static final double SEES = 20;
    private static final double SPEED = 0.3;
    /** The health and the speed of the hands of a player: the weapon does the rest. */
    private static final double BARE_HANDS = 1;
    private static final double STROLLS = 0.6;
    /** Chance to leave the manual of the style they fought in. */
    private static final float MANUAL = 0.25f;
    private static final float WEAPON = 0.05f;

    @Nullable
    private DuelMind mind;

    public WanderingCultivator(EntityType<? extends WanderingCultivator> type, Level level) {
        super(type, level);
        setDropChance(EquipmentSlot.MAINHAND, WEAPON);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, DuelSkill.DISCIPLE.health).add(Attributes.ATTACK_DAMAGE, BARE_HANDS).add(Attributes.MOVEMENT_SPEED, SPEED)
                .add(Attributes.FOLLOW_RANGE, SEES);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKILL, DuelSkill.DISCIPLE.ordinal());
        builder.define(STYLE, CombatStyles.SWORD);
    }

    // ------------------------------------------------------------------ who they are

    public DuelSkill skill() {
        return DuelSkill.values()[entityData.get(SKILL)];
    }

    /** Makes them someone, with the weapon of this style. */
    public void become(DuelSkill skill, String style) {
        entityData.set(SKILL, skill.ordinal());
        entityData.set(STYLE, style);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(skill.health);
        setHealth(getMaxHealth());
        WEAPONS.stream().filter(item -> CombatStyles.of(item.toStack()).filter(CombatStyles.weapon(style)::equals).isPresent()).findFirst()
                .ifPresent(item -> setItemSlot(EquipmentSlot.MAINHAND, item.toStack()));
    }

    @Override
    public String style(String weapon) {
        String style = entityData.get(STYLE);
        return CombatStyles.weapon(style).equals(weapon) ? style : weapon;
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group) {
        RandomSource random = level.getRandom();
        DuelSkill skill = DuelSkill.values()[random.nextInt(DuelSkill.values().length)];
        String weapon = CombatStyles.of(WEAPONS.get(random.nextInt(WEAPONS.size())).toStack()).orElse(CombatStyles.SWORD);
        List<String> learned = skill.learned ? CombatStyles.learnable(registryAccess()).filter(style -> CombatStyles.weapon(style).equals(weapon)).toList() : List.of();
        become(skill, learned.isEmpty() ? weapon : learned.get(random.nextInt(learned.size())));
        SpawnGroupData together = super.finalizeSpawn(level, difficulty, reason, group);
        setLeftHanded(false);                                                       // the movements are those of a right hand
        return together;
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable(getType().getDescriptionId() + "." + skill().getSerializedName());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Skill", skill().getSerializedName());
        tag.putString("Style", entityData.get(STYLE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        DuelSkill skill = DuelSkill.CODEC.byName(tag.getString("Skill"));
        if (skill != null) {
            entityData.set(SKILL, skill.ordinal());
        }
        if (tag.contains("Style")) {
            entityData.set(STYLE, tag.getString("Style"));
        }
    }

    // ------------------------------------------------------------------ what they do

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLLS) {
            @Override
            public boolean canUse() {
                return getTarget() == null && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return getTarget() == null && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        goalSelector.setControlFlag(Goal.Flag.JUMP, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) {
            return;
        }
        Fighter fighter = Fighter.of(this);
        if (mind == null) {
            mind = new DuelMind(this);
        }
        if (isNoAi()) {
            mind.calm();
        } else if (fighter.isLeftBehind()) {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().multiply(1.0 / Fighter.SLOWNESS, 1, 1.0 / Fighter.SLOWNESS));
        } else if (getTarget() != null && getTarget().isAlive()) {
            mind.tick(getTarget(), skill());
        } else {
            mind.calm();
        }
        fighter.tick(true);
        CombatSync.send(fighter);
    }

    @Override
    public boolean threatens(LivingEntity target) {
        return target == getTarget() || target instanceof Player player && !player.isSpectator();
    }

    @Override
    public void hit(LivingEntity target, StrikeAction blow) {
        Blows.wound(Fighter.of(this), blow, target, damageSources().source(DUEL, this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    // ------------------------------------------------------------------ what is left of them

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        String style = entityData.get(STYLE);
        if (byPlayer && !CombatStyles.weapon(style).equals(style) && random.nextFloat() < MANUAL) {
            spawnAtLocation(StyleManualItem.of(style));
        }
    }

    @Override
    protected int getBaseExperienceReward() {
        return 5 * (1 + skill().ordinal());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
