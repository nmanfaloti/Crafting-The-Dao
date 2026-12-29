package net.ctd.ctdmod.season.beast;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.EventHooks;
import org.joml.Vector3f;

/**
 * The Black Tortoise, the beast of winter: an island that walks. One can climb on its shell when it lies down, and it carries who
 * stands there. Hardly anything goes through it: what can be hurt is the serpent on its peak. See {@link TortoiseFight}.
 */
public class BlackTortoise extends DivineBeast {
    /** What its body does, besides walking. */
    public enum Act {
        NONE, REARS, ROARS, SHAKES
    }

    /** What its serpent does. */
    public enum Coil {
        WATCHES, RISES, BITES, BREATHES
    }

    private static final EntityDataAccessor<Boolean> LYING = SynchedEntityData.defineId(BlackTortoise.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(BlackTortoise.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COIL = SynchedEntityData.defineId(BlackTortoise.class, EntityDataSerializers.INT);
    /** What its serpent looks at. */
    private static final EntityDataAccessor<Vector3f> GAZE = SynchedEntityData.defineId(BlackTortoise.class, EntityDataSerializers.VECTOR3);
    private static final Block[] FLOWERS = {Blocks.LILY_OF_THE_VALLEY, Blocks.AZURE_BLUET, Blocks.BLUE_ORCHID, Blocks.CORNFLOWER};
    private static final int RIME = 0x9FE8FF;
    /** Each step is made of this many blocks laid across each other, for it to be round. */
    private static final int ROUND = 3;
    private static final int FREEZES = 9;
    private static final double FEET = 4.5;
    /** Above its shell, who jumps is still on it; a little under it too, for who is far from the server. */
    private static final double JUMPS = 3.2;
    private static final double SINKS = 1.1;

    private final List<BeastPart> shell = new ArrayList<>();
    private final BeastPart peak;
    private final BeastPart serpent;
    private final BeastPart head;
    private final BeastPart[] parts;
    /** From 0 when it stands to 1 when it lies on the ground. */
    private float sunk;
    private float sunkBefore;

    public BlackTortoise(EntityType<? extends BlackTortoise> type, Level level) {
        super(type, level);
        blocksBuilding = false;
        for (int step = 0; step < TortoiseSettings.STEPS.length; step++) {
            double radius = TortoiseSettings.STEPS[step];
            for (int i = 0; i < ROUND; i++) {
                double angle = Mth.HALF_PI * (i + 1) / (ROUND + 1);
                shell.add(new BeastPart(this, 2 * radius * Math.cos(angle), top(step) - top(step - 1), 2 * radius * Math.sin(angle)));
            }
        }
        peak = new BeastPart(this, TortoiseSettings.PEAK_WIDTH, TortoiseSettings.PEAK_HEIGHT, TortoiseSettings.PEAK_WIDTH);
        serpent = new BeastPart(this, TortoiseSettings.SERPENT_WIDTH, TortoiseSettings.SERPENT_HEIGHT);
        head = new BeastPart(this, 3, 2.6f);
        List<BeastPart> all = new ArrayList<>(List.of(serpent, head));                      // the serpent first: it is around the peak
        all.add(peak);
        all.addAll(shell);
        parts = all.toArray(BeastPart[]::new);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);           // its parts have the numbers that follow, on both sides
    }

    @Override
    public DivineKind kind() {
        return DivineKind.BLACK_TORTOISE;
    }

    @Override
    protected BeastFight newFight() {
        return new TortoiseFight(this);
    }

    @Override
    protected void bless(ServerPlayer giver) {
        giver.addEffect(new MobEffectInstance(CTDMobEffects.BLACK_BLESSING, BeastSettings.BLESSING_TICKS, 0, false, false, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LYING, false);
        builder.define(ACT, Act.NONE.ordinal());
        builder.define(COIL, Coil.WATCHES.ordinal());
        builder.define(GAZE, new Vector3f());
    }

    public Act act() {
        return Act.values()[Math.floorMod(entityData.get(ACT), Act.values().length)];
    }

    void act(Act act) {
        entityData.set(ACT, act.ordinal());
    }

    public Coil coil() {
        return Coil.values()[Math.floorMod(entityData.get(COIL), Coil.values().length)];
    }

    void coil(Coil coil) {
        entityData.set(COIL, coil.ordinal());
    }

    public Vec3 gaze() {
        return new Vec3(entityData.get(GAZE));
    }

    void gaze(Vec3 at) {
        entityData.set(GAZE, at.toVector3f());
    }

    void lie(boolean isLying) {
        entityData.set(LYING, isLying);
    }

    public boolean isLying() {
        return entityData.get(LYING);
    }

    public float sunk(float partialTick) {
        return Mth.lerp(partialTick, sunkBefore, sunk);
    }

    // WHAT IS ON IT

    /** The middle of the bottom of its shell. */
    private double base() {
        return getY() + TortoiseSettings.STANDS * (1 - sunk);
    }

    /** How high its shell is over its bottom, this far from its middle; 0 when it is not there. */
    public static double height(double far) {
        int steps = 0;
        for (double radius : TortoiseSettings.STEPS) {
            steps += far < radius ? 1 : 0;
        }
        return top(steps - 1);
    }

    /** How high the top of this step is over the bottom of its shell; 0 before the first. */
    public static double top(int step) {
        return step < 0 ? 0 : TortoiseSettings.FIRST_STEP + step * TortoiseSettings.NEXT_STEPS;
    }

    @Override
    public boolean carries(Entity someone) {
        return isGround() && isOn(someone, position(), base());
    }

    private static boolean isOn(Entity someone, Vec3 middle, double base) {
        double height = height(Math.hypot(someone.getX() - middle.x, someone.getZ() - middle.z));
        double over = someone.getY() - base - height;
        return height > 0 && over > -SINKS && over < JUMPS;
    }

    @Override
    boolean isGround() {
        return mode() != Mode.LEAVES;
    }

    @Override
    public boolean isPickable() {
        return false;                                                                       // only its parts are
    }

    @Override
    boolean isReachable() {
        return !isRemoved();
    }

    @Override
    public void tick() {
        Vec3 before = position();
        double base = base();
        float yaw = getYRot();
        super.tick();
        sunkBefore = sunk;
        sunk = Mth.clamp(sunk + (isLying() ? TortoiseSettings.FALLS : -TortoiseSettings.RISES), 0, 1);
        if (!level().isClientSide) {
            boolean isResting = mode() == Mode.BLESSES || mode() == Mode.BOWS;
            if (mode() != Mode.FIGHTS) {
                lie(isResting || mode() == Mode.WATCHES && position().distanceToSqr(before) < 1.0e-4);
            }
        }
        place();
        for (Player player : level().players()) {
            if (!isGround() || player.isSpectator() || player.getAbilities().flying || player.isPassenger() || !isOn(player, before, base)) {
                continue;
            }
            if (player instanceof ServerPlayer rider && rider.connection != null) {
                rider.connection.aboveGroundTickCount = 0;
            } else if (player.isLocalPlayer()) {
                Vec3 off = player.position().subtract(before.x, base, before.z).yRot((yaw - getYRot()) * Mth.DEG_TO_RAD);
                Vec3 moved = new Vec3(getX(), base(), getZ()).add(off).subtract(player.position());
                if (moved.lengthSqr() > 1.0e-8 && level().noBlockCollision(player, player.getBoundingBox().move(moved).deflate(0.01))) {
                    player.setPos(player.position().add(moved));
                }
            }
        }
    }

    private void place() {
        double base = base();
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        for (int i = 0; i < shell.size(); i++) {
            shell.get(i).place(new Vec3(getX(), base + (top(i / ROUND) + top(i / ROUND - 1)) / 2, getZ()));
        }
        double top = top(TortoiseSettings.STEPS.length - 1);
        peak.place(new Vec3(getX(), base + top + TortoiseSettings.PEAK_HEIGHT / 2, getZ()));
        serpent.place(new Vec3(getX(), base + top + TortoiseSettings.SERPENT_HEIGHT / 2, getZ()));
        head.place(position().add(ahead.scale(10.6)).add(0, base - getY() + 1.3 + 1.2 * (1 - sunk), 0));
    }

    // IT IS HURT

    private static boolean isAbsolute(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    boolean hurtAt(BeastPart part, DamageSource source, float amount) {
        boolean isNear = source.getEntity() != null && carries(source.getEntity());
        float through = part == serpent ? isNear ? 1 : TortoiseSettings.FROM_AFAR : part == head ? TortoiseSettings.HEAD : TortoiseSettings.SHELL;
        return struck(source, amount, through);
    }

    /** By something that strikes all around: who is on its back reaches its serpent. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return struck(source, amount, source.getEntity() != null && carries(source.getEntity()) ? 1 : TortoiseSettings.SHELL);
    }

    private boolean struck(DamageSource source, float amount, float through) {
        boolean hurt = super.hurt(source, isAbsolute(source) ? amount : amount * through);
        if (hurt && !level().isClientSide && through <= TortoiseSettings.SHELL) {
            playSound(SoundEvents.SHIELD_BLOCK, 1.2f, 0.6f);
        }
        return hurt;
    }

    // IT WALKS

    @Override
    protected boolean walks() {
        return mode() != Mode.LEAVES;
    }

    @Override
    protected double swiftness() {
        return walks() ? 0.4 : 0.8;
    }

    @Override
    protected double climbs(double slope) {
        return slope < -5 ? -0.55 : Mth.clamp(slope, -0.14, 0.14);                          // slowly, for who stands on it
    }

    /** Between its feet. */
    @Override
    double ground(double x, double z) {
        return (soil(x, z) + soil(x - FEET, z - FEET) + soil(x + FEET, z - FEET) + soil(x - FEET, z + FEET) + soil(x + FEET, z + FEET)) / 5;
    }

    @Override
    protected double girth() {
        return 7;
    }

    @Override
    protected double bowsAt() {
        return TortoiseSettings.BOWS_AT;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; parts != null && i < parts.length; i++) {
            parts[i].setId(id + i + 1);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    /** Water freezes, snow lies down, and flowers come through it. */
    @Override
    public void passes() {
        if (!EventHooks.canEntityGrief(level(), this)) {
            return;
        }
        for (BlockPos column : BlockPos.betweenClosed(blockPosition().offset(-FREEZES, 0, -FREEZES), blockPosition().offset(FREEZES, 0, FREEZES))) {
            if (!level().hasChunkAt(column)) {
                continue;
            }
            BlockPos over = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            BlockState under = level().getBlockState(over.below());
            if (under.getFluidState().is(Fluids.WATER) && under.is(Blocks.WATER)) {
                level().setBlockAndUpdate(over.below(), Blocks.FROSTED_ICE.defaultBlockState());
                level().scheduleTick(over.below(), Blocks.FROSTED_ICE, Mth.nextInt(random, 200, 400));
            } else if (random.nextInt(24) == 0 && level().getBlockState(over).isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level(), over)) {
                level().setBlockAndUpdate(over, Blocks.SNOW.defaultBlockState());
            }
        }
        sow(FLOWERS, RIME);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(10);
    }

    @Override
    protected SoundEvent cry() {
        return SoundEvents.WARDEN_ROAR;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ELDER_GUARDIAN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT;
    }

    @Override
    public float getVoicePitch() {
        return Mth.lerp(random.nextFloat(), 0.5f, 0.6f);
    }
}
