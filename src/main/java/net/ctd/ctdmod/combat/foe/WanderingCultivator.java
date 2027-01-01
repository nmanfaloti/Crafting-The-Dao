package net.ctd.ctdmod.combat.foe;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.combat.WeaponTemper;
import net.ctd.ctdmod.combat.action.CombatAction;
import net.ctd.ctdmod.combat.action.GuardAction;
import net.ctd.ctdmod.combat.action.RouseAction;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ColorParticleOption;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.foe.boss.LeaderFight;
import net.ctd.ctdmod.combat.foe.boss.world.Exile;
import net.ctd.ctdmod.combat.foe.path.CultivatorPath;
import net.ctd.ctdmod.combat.foe.world.Visit;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StyleManualItem;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.sect.SectMember;
import net.ctd.ctdmod.sect.outfit.Outfit;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.SkillManualItem;
import net.ctd.ctdmod.skill.Skills;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.registries.DeferredItem;

/** Someone who walks the world on their {@link CultivatorPath}, that tells whom they attack: they fight by the rules, the movements and the styles of the players. */
public final class WanderingCultivator extends PathfinderMob implements CombatFoe {
    private static final EntityDataAccessor<Integer> SKILL = SynchedEntityData.defineId(WanderingCultivator.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(WanderingCultivator.class, EntityDataSerializers.STRING);
    /** What they strike with, by weapon. */
    private static final List<DeferredItem<SpiritWeaponItem>> WEAPONS = List.of(ForgeWeapons.MORTAL_SWORD, ForgeWeapons.MORTAL_SPEAR, ForgeWeapons.MORTAL_GAUNTLETS,
            ForgeWeapons.MORTAL_KATANA, ForgeWeapons.MORTAL_SCYTHE, ForgeWeapons.MORTAL_DAGGERS);
    /** Like the blow of a player, it does not depend on the difficulty. */
    private static final ResourceKey<DamageType> DUEL = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "duel"));
    private static final EntityDataAccessor<Integer> TEMPERAMENT = SynchedEntityData.defineId(WanderingCultivator.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> PATH = SynchedEntityData.defineId(WanderingCultivator.class, EntityDataSerializers.STRING);
    /** Their place in a sect, as {@link SectMember#told}: nothing for those who wander. */
    private static final EntityDataAccessor<String> SECT = SynchedEntityData.defineId(WanderingCultivator.class, EntityDataSerializers.STRING);
    /** The armour of no sect that they wear: nothing for most. */
    private static final EntityDataAccessor<String> ARMOUR = SynchedEntityData.defineId(WanderingCultivator.class, EntityDataSerializers.STRING);
    /** Of the fight they lead. */
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(WanderingCultivator.class, EntityDataSerializers.INT);
    private static final String EXILE_TAG = "Exile";
    private static final String PATH_TAG = "Path";
    private static final String ARMOUR_TAG = "Armour";
    private static final String HOSTILE_TAG = "Hostile";
    private static final String ELDER_TAG = "Elder";
    private static final String TEMPERAMENT_TAG = "Temperament";
    private static final String ROUSED_TAG = "Roused";
    private static final String IDLE_TAG = "Idle";
    /** A master who has lost this share of their health holds nothing back any more. */
    private static final float ROUSES = 0.5f;
    /** What their flame gives, as a share, and how long it burns if the fight lasts, in ticks. */
    private static final float FLAME = 0.5f;
    private static final int BURNS = 1200;
    private static final double SEES = 20;
    private static final double SPEED = 0.3;
    /** The health and the speed of the hands of a player: the weapon does the rest. */
    private static final double BARE_HANDS = 1;
    private static final double STROLLS = 0.6;
    private static final double FOLLOWS = 0.8;
    /** The mist goes around them, from this near to this far, in blocks, and up to this share of their height. */
    private static final float MIST_NEAR = 0.35f;
    private static final float MIST_FAR = 0.75f;
    private static final float MIST_HEIGHT = 0.9f;
    /** Chance to leave the manual of the style they fought in. */
    private static final float MANUAL = 0.25f;
    private static final float WEAPON = 0.05f;

    @Nullable
    private DuelMind mind;
    /** Only for the head of a sect. */
    @Nullable
    private LeaderFight leader;
    /** Only while they fight in their own world. */
    @Nullable
    private Exile exile;
    private boolean roused;
    private boolean idle;
    /** Whether they attack players on sight: those from before there were paths did. */
    private boolean hostile = true;
    /** The one they walk with. */
    @Nullable
    private UUID elder;
    /** Only for those who came by themselves. */
    @Nullable
    private Visit visit;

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
        builder.define(TEMPERAMENT, Temperament.EVEN.ordinal());
        builder.define(PATH, CultivatorPath.UNORTHODOX.location().toString());
        builder.define(SECT, "");
        builder.define(PHASE, 0);
        builder.define(ARMOUR, "");
    }

    // ------------------------------------------------------------------ who they are

    public DuelSkill skill() {
        return DuelSkill.values()[entityData.get(SKILL)];
    }

    public Temperament temperament() {
        return Temperament.values()[entityData.get(TEMPERAMENT)];
    }

    public void setTemperament(Temperament temperament) {
        entityData.set(TEMPERAMENT, temperament.ordinal());
    }

    public ResourceLocation pathId() {
        return ResourceLocation.parse(entityData.get(PATH));
    }

    /** Nothing if it is gone from the data of the world. */
    public Optional<CultivatorPath> path() {
        return registryAccess().registryOrThrow(CTDRegistries.CULTIVATOR_PATH).getOptional(pathId());
    }

    /** @param hostile whether they attack players on sight */
    public void take(ResourceLocation path, boolean hostile) {
        entityData.set(PATH, path.toString());
        this.hostile = hostile;
    }

    /** What their sect taught them, besides the use of their weapon. */
    private final class Lessons implements Teachings {
        @Override
        public List<Skill> arts() {
            return leader != null ? leader.arts() : taught();
        }

        @Override
        public Optional<Flow> flow() {
            return leader != null ? leader.flow() : Optional.empty();
        }

        @Override
        public int rest(DuelSkill skill) {
            return leader != null ? leader.rest() : skill.artRest;
        }
    }

    /** The fight they lead as the head of a sect, if they are and once they have lived a moment. */
    public Optional<LeaderFight> leads() {
        return Optional.ofNullable(leader);
    }

    /** Where they come from, if they are in their own world. */
    public Optional<Exile> exile() {
        return Optional.ofNullable(exile);
    }

    /** They have just come to their own world, or back from it. */
    public void settle(@Nullable Exile place) {
        exile = place;
        leader = null;
        mind = null;
    }

    /** That of the fight they lead, from 0. Known by everyone. */
    public int phase() {
        return entityData.get(PHASE);
    }

    private List<Skill> taught() {
        return member().flatMap(place -> place.rules(registryAccess())).stream().flatMap(rules -> rules.arts().stream()).flatMap(art -> Skills.get(registryAccess(), art.skill()).stream()).toList();
    }

    /** Their place in a sect, if they have one: see {@link Sect#enlist}. */
    public Optional<SectMember> member() {
        return SectMember.heard(entityData.get(SECT));
    }

    public void join(SectMember place) {
        entityData.set(SECT, place.told());
    }

    /** From now on they are seen in this armour, and may leave a piece of it. It does not protect them: their skill already tells how much they stand. */
    public void wear(ResourceLocation outfit) {
        entityData.set(ARMOUR, outfit.toString());
    }

    /** That of their sect, or the armour they found. Nothing for those in the plain clothes of their path. */
    public Optional<ResourceLocation> outfit() {
        return member().flatMap(place -> place.rules(registryAccess())).map(Sect.Member::outfit)
                .or(() -> Optional.of(entityData.get(ARMOUR)).filter(told -> !told.isEmpty()).map(ResourceLocation::parse));
    }

    public boolean isHostile() {
        return hostile;
    }

    public void follow(WanderingCultivator elder) {
        this.elder = elder.getUUID();
    }

    @Nullable
    WanderingCultivator elder() {
        return elder != null && level() instanceof ServerLevel level && level.getEntity(elder) instanceof WanderingCultivator one && one.isAlive() ? one : null;
    }

    boolean walksWith(WanderingCultivator other) {
        return getUUID().equals(other.elder) || other.getUUID().equals(elder);
    }

    /** From now on they are only passing by. */
    public void visit(Visit visit) {
        this.visit = visit;
    }

    /** Whether they have already lit their weapon: that happens once. */
    public boolean isRoused() {
        return roused;
    }

    /** From now on they want nothing and only take blows. Unlike a creature without AI, they are still pushed, thrown up, broken and fall. */
    public void makeIdle() {
        idle = true;
        goalSelector.removeAllGoals(goal -> !(goal instanceof FloatGoal));
        targetSelector.removeAllGoals(goal -> true);
        setTarget(null);
        getNavigation().stop();
    }

    public boolean isIdle() {
        return idle;
    }

    /** Makes them someone, with the weapon of this style. */
    public void become(DuelSkill skill, String style) {
        entityData.set(SKILL, skill.ordinal());
        entityData.set(STYLE, style);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(skill.health);
        setHealth(getMaxHealth());
        WEAPONS.stream().filter(item -> CombatStyles.of(item.toStack()).filter(CombatStyles.weapon(style)::equals).isPresent()).findFirst()
                .ifPresent(item -> hold(item.toStack(), WEAPON));
    }

    /** @param drops chance that they leave it to the player who beats them */
    public void hold(ItemStack weapon, float drops) {
        setItemSlot(EquipmentSlot.MAINHAND, weapon);
        setDropChance(EquipmentSlot.MAINHAND, drops);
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
        List<Holder.Reference<CultivatorPath>> paths = CultivatorPath.all(registryAccess());
        Holder.Reference<CultivatorPath> path = paths.get(random.nextInt(paths.size()));
        beBorn(path, DuelSkill.values()[random.nextInt(DuelSkill.values().length)], random);
        dress(path.value(), random);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** Makes them someone on this path; chance gives the rest. */
    public void beBorn(Holder.Reference<CultivatorPath> path, DuelSkill skill, RandomSource random) {
        take(path.key().location(), random.nextFloat() < path.value().attacks());
        String weapon = Odds.pick(WEAPONS.stream().flatMap(item -> CombatStyles.of(item.toStack()).stream()).toList(), path.value()::likes, random.nextFloat());
        List<String> learned = skill.learned ? CombatStyles.common(registryAccess()).filter(style -> CombatStyles.weapon(style).equals(weapon)).toList() : List.of();
        become(skill, learned.isEmpty() ? weapon : learned.get(random.nextInt(learned.size())));
        setTemperament(Temperament.MARKED.get(random.nextInt(Temperament.MARKED.size())));
    }

    /** Some of those who wander have found armour on their way: chance tells who, and which. */
    public void dress(CultivatorPath path, RandomSource random) {
        Optional.ofNullable(path.armour().get(skill())).flatMap(armour -> armour.pick(random.nextFloat(), random.nextFloat())).ifPresent(this::wear);
    }

    /** The movements are those of a right hand. */
    @Override
    public boolean isLeftHanded() {
        return false;
    }

    @Override
    protected Component getTypeName() {
        String key = getType().getDescriptionId() + ".";
        Component name = member().map(place -> Sect.title(place.sect(), place.rank()))
                .orElseGet(() -> Component.translatable(key + skill().getSerializedName(), CultivatorPath.title(pathId())));
        MutableComponent whole = temperament() == Temperament.EVEN ? name.copy()
                : Component.translatable(key + "tempered", name, Component.translatable("temperament.ctdmod." + temperament().getSerializedName()));
        Optional<TextColor> sect = member().flatMap(place -> registryAccess().registryOrThrow(CTDRegistries.SECT).getOptional(place.sect())).map(Sect::color);
        return sect.or(() -> path().map(CultivatorPath::color)).map(color -> whole.withStyle(style -> style.withColor(color))).orElse(whole);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Skill", skill().getSerializedName());
        tag.putString("Style", entityData.get(STYLE));
        tag.putString(TEMPERAMENT_TAG, temperament().getSerializedName());
        tag.putBoolean(ROUSED_TAG, roused);
        tag.putBoolean(IDLE_TAG, idle);
        tag.putString(PATH_TAG, entityData.get(PATH));
        tag.putBoolean(HOSTILE_TAG, hostile);
        tag.putString(ARMOUR_TAG, entityData.get(ARMOUR));
        member().ifPresent(place -> place.save(tag));
        if (elder != null) {
            tag.putUUID(ELDER_TAG, elder);
        }
        if (visit != null) {
            visit.save(tag);
        }
        if (exile != null) {
            Exile.CODEC.encodeStart(NbtOps.INSTANCE, exile).ifSuccess(told -> tag.put(EXILE_TAG, told));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        DuelSkill skill = DuelSkill.CODEC.byName(tag.getString("Skill"));
        if (skill != null) {
            entityData.set(SKILL, skill.ordinal());
        }
        Temperament temperament = Temperament.CODEC.byName(tag.getString(TEMPERAMENT_TAG));
        if (temperament != null) {
            setTemperament(temperament);
        }
        roused = tag.getBoolean(ROUSED_TAG);
        if (tag.getBoolean(IDLE_TAG)) {
            makeIdle();
        }
        ResourceLocation path = ResourceLocation.tryParse(tag.getString(PATH_TAG));
        if (tag.contains(PATH_TAG) && path != null) {
            take(path, tag.getBoolean(HOSTILE_TAG));
        }
        ResourceLocation armour = ResourceLocation.tryParse(tag.getString(ARMOUR_TAG));
        if (armour != null && !armour.getPath().isEmpty()) {
            wear(armour);
        }
        elder = tag.hasUUID(ELDER_TAG) ? tag.getUUID(ELDER_TAG) : null;
        visit = Visit.load(tag);
        exile = tag.contains(EXILE_TAG) ? Exile.CODEC.parse(NbtOps.INSTANCE, tag.get(EXILE_TAG)).result().orElse(null) : null;
        if (tag.contains("Style")) {
            entityData.set(STYLE, tag.getString("Style"));
        }
        SectMember.load(tag).ifPresent(place -> {
            join(place);
            if (SectMember.isBorn(tag)) {
                registryAccess().registryOrThrow(CTDRegistries.SECT).getHolder(Sect.key(place.sect())).ifPresent(sect -> Sect.enlist(this, sect, place.rank()));
            }
        });
    }

    // ------------------------------------------------------------------ what they do

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(4, new FollowElderGoal(this, FOLLOWS));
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
        targetSelector.addGoal(1, new StrikeBackGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true, this::seeksFight));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, WanderingCultivator.class, true, this::seeksFight));
        goalSelector.setControlFlag(Goal.Flag.JUMP, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            breatheMist();
            return;
        }
        if (visit != null && visit.ends(this)) {
            discard();
        }
        if (!isAlive()) {
            return;
        }
        Fighter fighter = Fighter.of(this);
        if (mind == null) {
            mind = new DuelMind(this, new Lessons());
            leader = member().flatMap(place -> place.rules(registryAccess())).flatMap(Sect.Member::leader).map(rules -> new LeaderFight(this, rules, exile)).orElse(null);
        }
        if (leader != null && !isNoAi() && !idle) {
            leader.tick();
            if (isRemoved()) {
                return;                                                         // they go on elsewhere
            }
            entityData.set(PHASE, leader.phase());
        }
        if (isNoAi() || leader != null && leader.isStill()) {
            mind.calm();
        } else if (fighter.isLeftBehind()) {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().multiply(1.0 / Fighter.SLOWNESS, 1, 1.0 / Fighter.SLOWNESS));
        } else if (getTarget() != null && getTarget().isAlive()) {
            rouse(fighter);
            mind.tick(getTarget(), new DuelTraits(skill(), temperament(), roused));
        } else {
            mind.calm();
            WeaponTemper.quench(fighter);
        }
        fighter.tick(true);
        CombatSync.send(fighter);
    }

    private void breatheMist() {
        if (isAlive() && !isInvisible()) {
            path().flatMap(CultivatorPath::mist).ifPresent(color -> {
                float way = random.nextFloat() * Mth.TWO_PI;
                float far = Mth.lerp(random.nextFloat(), MIST_NEAR, MIST_FAR);
                level().addParticle(ColorParticleOption.create(CTDParticles.MIST.get(), FastColor.ARGB32.opaque(color.getValue())),
                        getX() + Mth.cos(way) * far, getY() + random.nextFloat() * getBbHeight() * MIST_HEIGHT, getZ() + Mth.sin(way) * far, 0, 0, 0);
            });
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || leader != null && leader.isUntouched() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** Also when they go to another world or when nobody is near any more, which {@link #remove} does not hear of. */
    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (leader != null) {
            leader.end();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (exile != null && reason.shouldDestroy() && level() instanceof ServerLevel there) {
            exile.free(there);
        }
    }

    /** Whether they attack this one without having been struck. */
    private boolean seeksFight(LivingEntity other) {
        return other instanceof Player player ? hostile && !player.isSpectator()
                : other instanceof WanderingCultivator one && !one.idle && path().filter(path -> path.enemies().contains(one.pathId())).isPresent();
    }

    /** The second half of a fight against a master is another one. */
    private void rouse(Fighter fighter) {
        CombatAction now = fighter.action();
        if (roused) {
            if (!(now instanceof RouseAction) && WeaponTemper.on(this) == null) {
                light(fighter);
            }
        } else if (skill() == DuelSkill.MASTER && getHealth() <= getMaxHealth() * ROUSES && fighter.isFree() && (now == null || now instanceof GuardAction || now instanceof StrikeAction)) {
            roused = true;
            fighter.begin(new RouseAction(() -> light(fighter)));
        }
    }

    /** Always the same flame for the same one: those of heaven and earth. */
    private void light(Fighter fighter) {
        List<Holder.Reference<AlchemyFlame>> flames = registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).holders()
                .filter(flame -> flame.value().carried().flatMap(AlchemyFlame.Carried::grade).isPresent()).toList();
        if (!flames.isEmpty()) {
            WeaponTemper.kindle(fighter, flames.get(Math.floorMod(getUUID().hashCode(), flames.size())), FLAME, BURNS);
        }
    }

    @Override
    public boolean threatens(LivingEntity target) {
        return target == getTarget() || seeksFight(target);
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
        if (byPlayer) {
            leaveClothes();
            leaveManuals();
        }
    }

    private void leaveManuals() {
        member().flatMap(place -> place.rules(registryAccess())).ifPresent(rules -> rules.arts().stream().filter(art -> art.isLeft(random.nextFloat())).forEach(art -> spawnAtLocation(SkillManualItem.of(art.skill()))));
        if (leader != null && !leader.rules().leaves().isEmpty()) {
            List<ResourceLocation> leaves = leader.rules().leaves();
            spawnAtLocation(SkillManualItem.of(leaves.get(random.nextInt(leaves.size()))));
        }
    }

    private void leaveClothes() {
        outfit().flatMap(outfit -> registryAccess().registryOrThrow(CTDRegistries.OUTFIT).getHolder(Outfit.key(outfit)))
                .flatMap(outfit -> OutfitItem.left(outfit, random.nextFloat(), random.nextFloat())).ifPresent(this::spawnAtLocation);
    }

    @Override
    protected int getBaseExperienceReward() {
        return leader != null ? leader.rules().experience() : 5 * (1 + skill().ordinal());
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
